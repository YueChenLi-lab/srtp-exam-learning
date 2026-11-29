package com.project.platform.service;

import com.alibaba.fastjson2.JSON;
import com.project.platform.entity.Question;
import com.project.platform.exception.CustomException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;

@Service
public class PracticeService {
    private final JdbcClient sql;
    private final LearningQuestions generator;
    private final LearningDocumentReader documents;

    public PracticeService(JdbcTemplate jdbc, LearningQuestions generator, LearningDocumentReader documents) {
        this.sql = JdbcClient.create(jdbc);
        this.generator = generator;
        this.documents = documents;
    }

    public record SetRow(long id, String name, String createdAt) {}
    private record StoredSet(long id, String name, String content) {}
    private record StoredWrong(long id, String sourceType, String question, String userAnswer, int wrongCount, boolean mastered, String updatedAt) {}
    public record SetView(long id, String name, List<LearningQuestions.Node> nodes, List<LearningQuestions.Edge> edges, List<LearningQuestions.View> questions) {}
    public record WrongItem(long id, String sourceType, LearningQuestions.View question, String userAnswer,
                            String answer, String analysis, int wrongCount, boolean mastered, String updatedAt) {}
    public record Attempt(String answer, Boolean selfCorrect) {}

    public SetView importFile(int student, MultipartFile file) {
        String name = Objects.toString(file.getOriginalFilename(), "我的学习资料")
                .replace('\\', '/').replaceFirst("^.*/", "").strip();
        if (name.isBlank() || name.length() > 200) throw new CustomException("文件名须为 1–200 个字符");
        LearningQuestions.Material material = generator.material(name, documents.extract(file));
        var key = new org.springframework.jdbc.support.GeneratedKeyHolder();
        sql.sql("INSERT INTO practice_set(student_id,name,content) VALUES(?,?,?)")
                .params(student, name, JSON.toJSONString(material)).update(key);
        return new SetView(Objects.requireNonNull(key.getKey()).longValue(), name, material.nodes(), material.edges(),
                material.questions().stream().map(LearningQuestions::view).toList());
    }

    public List<SetRow> list(int student) {
        return sql.sql("SELECT id,name,created_at FROM practice_set WHERE student_id=? ORDER BY id DESC LIMIT 100")
                .param(student).query((row, n) -> new SetRow(row.getLong(1), row.getString(2), row.getString(3))).list();
    }

    public SetView get(int student, long id) {
        StoredSet stored = getSet(student, id);
        var material = JSON.parseObject(stored.content(), LearningQuestions.Material.class);
        return new SetView(id, stored.name(), material.nodes(), material.edges(), material.questions().stream().map(LearningQuestions::view).toList());
    }

    @Transactional
    public LearningQuestions.Feedback answer(int student, long set, int item, Attempt attempt) {
        var material = JSON.parseObject(getSet(student, set).content(), LearningQuestions.Material.class);
        Question q = material.questions().stream().filter(question -> question.getId() == item).findFirst()
                .orElseThrow(() -> missing("题目"));
        return grade(student, "practice", set + ":" + item, q, attempt);
    }

    @Transactional
    public LearningQuestions.Feedback retry(int student, long id, Attempt attempt) {
        StoredWrong wrong = sql.sql("""
                SELECT id,source_type,question,user_answer,wrong_count,mastered,updated_at
                FROM wrong_question WHERE student_id=? AND id=? FOR UPDATE
                """).params(student, id).query(PracticeService::readWrong).optional()
                .orElseThrow(() -> missing("错题"));
        Question q = JSON.parseObject(wrong.question(), Question.class);
        String answer = checked(attempt);
        Boolean correct = result(q, attempt, answer);
        if (correct != null) {
            sql.sql("UPDATE wrong_question SET mastered=?, user_answer=?, wrong_count=wrong_count+? WHERE student_id=? AND id=?")
                    .params(correct, answer, correct ? 0 : 1, student, id).update();
        }
        return feedback(q, correct);
    }

    public void recordExamWrong(int student, Question q, String answer) {
        addWrong(student, "exam", q.getId().toString(), q, answer);
    }

    public List<WrongItem> wrongs(int student, String filter, int offset) {
        if (offset < 0 || !List.of("all", "open", "mastered").contains(filter)) throw new CustomException("筛选参数无效");
        return sql.sql("""
                SELECT id,source_type,question,user_answer,wrong_count,mastered,updated_at
                FROM wrong_question WHERE student_id=?
                AND (?='all' OR mastered=(?='mastered'))
                ORDER BY updated_at DESC,id DESC LIMIT 50 OFFSET ?
                """).params(student, filter, filter, offset).query(PracticeService::readWrong).list().stream()
                .map(w -> {
                    Question q = JSON.parseObject(w.question(), Question.class);
                    return new WrongItem(w.id(), w.sourceType(), LearningQuestions.view(q), w.userAnswer(), q.getAnswer(),
                            q.getAnalysis(), w.wrongCount(), w.mastered(), w.updatedAt());
                }).toList();
    }

    public void deleteWrong(int student, long id) {
        if (sql.sql("DELETE FROM wrong_question WHERE student_id=? AND id=?").params(student, id).update() == 0) {
            throw missing("错题");
        }
    }

    private LearningQuestions.Feedback grade(int student, String source, String key, Question q, Attempt attempt) {
        String answer = checked(attempt);
        Boolean correct = result(q, attempt, answer);
        if (Boolean.FALSE.equals(correct)) {
            addWrong(student, source, key, q, answer);
        } else if (Boolean.TRUE.equals(correct)) {
            sql.sql("UPDATE wrong_question SET mastered=TRUE WHERE student_id=? AND source_type=? AND source_key=?")
                    .params(student, source, key).update();
        }
        return feedback(q, correct);
    }

    private static Boolean result(Question q, Attempt attempt, String answer) {
        if (LearningQuestions.subjective(q)) return attempt.selfCorrect();
        return LearningQuestions.correct(q, answer);
    }

    private static LearningQuestions.Feedback feedback(Question q, Boolean correct) {
        String outcome = correct == null ? "review" : correct ? "correct" : "incorrect";
        return new LearningQuestions.Feedback(outcome, q.getAnswer(), q.getAnalysis(), Boolean.FALSE.equals(correct));
    }

    private static String checked(Attempt attempt) {
        if (attempt == null || attempt.answer() == null || attempt.answer().isBlank() || attempt.answer().length() > 2000) {
            throw new CustomException("请输入 1–2,000 个字符的答案");
        }
        return attempt.answer().strip();
    }

    private void addWrong(int student, String source, String key, Question q, String answer) {
        String stored = JSON.toJSONString(q);
        sql.sql("""
                INSERT INTO wrong_question(student_id,source_type,source_key,question,user_answer) VALUES(?,?,?,?,?)
                ON DUPLICATE KEY UPDATE question=?, user_answer=?, wrong_count=wrong_count+1, mastered=FALSE
                """).params(student, source, key, stored, answer, stored, answer).update();
    }

    private StoredSet getSet(int student, long id) {
        return sql.sql("SELECT id,name,content FROM practice_set WHERE student_id=? AND id=?").params(student, id)
                .query((row, n) -> new StoredSet(row.getLong(1), row.getString(2), row.getString(3))).optional()
                .orElseThrow(() -> missing("练习资料"));
    }

    private static StoredWrong readWrong(java.sql.ResultSet row, int n) throws java.sql.SQLException {
        return new StoredWrong(row.getLong(1), row.getString(2), row.getString(3), row.getString(4),
                row.getInt(5), row.getBoolean(6), row.getString(7));
    }

    private static CustomException missing(String name) {
        return new CustomException(HttpStatus.NOT_FOUND, name + "不存在");
    }
}
