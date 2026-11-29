package com.project.platform.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.project.platform.entity.Question;
import com.project.platform.exception.CustomException;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class LearningQuestions {
    public static final List<String> TYPES = List.of("单选", "多选", "填空", "图片", "主观", "解答");
    private static final Set<String> DIFFICULTIES = Set.of("简单", "中等", "困难");
    private static final Pattern DEFINITION = Pattern.compile("^([^：:=]{2,30})(?:[:：=]|是指|是)(.{4,})$");
    private static final Pattern HEADING = Pattern.compile("^(?:#{1,6}\\s+|第.{1,8}[章节]\\s*|[一二三四五六七八九十]+[、．.]\\s*)(.+)$");
    private final AiService ai;

    public LearningQuestions(AiService ai) {
        this.ai = ai;
    }

    public record Node(String id, String label, String kind, String excerpt) {}
    public record Edge(String source, String target, String relation) {}
    public record Material(List<Node> nodes, List<Edge> edges, List<Question> questions) {}
    private record Fact(String term, String description, String section, boolean definition) {}
    public record Prompt(String text, List<String> types, Integer perType, String difficulty, String engine) {}
    public record View(Integer id, String title, String type, List<String> options, String imageText, String category, int score) {}
    public record Feedback(String outcome, String reference, String analysis, boolean savedToWrongBook) {}

    public List<Question> generate(Prompt prompt) {
        if (prompt == null) throw new CustomException("请输入出题文本");
        String text = cleanText(prompt.text());
        List<String> types = prompt.types() == null || prompt.types().isEmpty() ? TYPES : prompt.types().stream().distinct().toList();
        if (types.stream().anyMatch(t -> !TYPES.contains(t))) throw new CustomException("选择了不支持的题型");
        int count = prompt.perType() == null ? 1 : prompt.perType();
        if (count < 1 || count > 5 || count * types.size() > 20) throw new CustomException("每类 1–5 道，单次最多 20 道");
        String difficulty = prompt.difficulty() == null ? "中等" : prompt.difficulty();
        if (!DIFFICULTIES.contains(difficulty)) throw new CustomException("难度无效");
        if ("ai".equals(prompt.engine())) {
            String output = ai.generateFromText(text, types, count, difficulty);
            try {
                var array = JSON.parseObject(output).getJSONArray("questions");
                List<Question> generated = new ArrayList<>();
                for (Object entry : array) {
                    JSONObject item = (JSONObject) entry;
                    if (item.get("options") instanceof List<?> options) item.put("options", JSON.toJSONString(options));
                    generated.add(validate(item.toJavaObject(Question.class)));
                }
                for (String type : types) {
                    if (generated.stream().filter(q -> type.equals(q.getType())).count() != count) {
                        throw new IllegalArgumentException();
                    }
                }
                if (generated.size() != count * types.size()) throw new IllegalArgumentException();
                return generated;
            } catch (RuntimeException e) {
                throw new CustomException("AI 返回的题目格式不完整，请重试或切换本地出题");
            }
        }
        if (prompt.engine() != null && !"local".equals(prompt.engine())) throw new CustomException("出题方式无效");
        return makeQuestions(facts(text), types, count, difficulty);
    }

    public Material material(String name, String text) {
        List<Fact> facts = facts(cleanText(text));
        List<Node> nodes = new ArrayList<>();
        List<Edge> edges = new ArrayList<>();
        nodes.add(new Node("root", clip(name, 70), "资料", ""));
        Map<String, String> sections = new LinkedHashMap<>();
        for (int i = 0; i < facts.size(); i++) {
            Fact fact = facts.get(i);
            String parent = sections.computeIfAbsent(fact.section(), section -> {
                String id = "section-" + sections.size();
                nodes.add(new Node(id, section, "章节", ""));
                edges.add(new Edge("root", id, "包含"));
                return id;
            });
            String id = "point-" + i;
            nodes.add(new Node(id, fact.term(), "知识点", fact.description()));
            edges.add(new Edge(parent, id, "包含"));
        }
        for (int i = 0; i < facts.size(); i++) {
            for (int j = 0; j < facts.size(); j++) {
                if (i != j && facts.get(j).definition() && facts.get(i).description().contains(facts.get(j).term())) {
                    edges.add(new Edge("point-" + i, "point-" + j, "提及"));
                }
            }
        }
        List<Question> questions = new ArrayList<>();
        for (int i = 0; i < facts.size(); i++) {
            Fact fact = facts.get(i);
            for (String type : List.of("单选", "填空", "解答")) {
                Question question = fromFact(fact, type, facts, i, "中等");
                question.setCategory(fact.term());
                question.setId(questions.size() + 1);
                questions.add(question);
            }
        }
        return new Material(nodes, edges, questions);
    }

    private static String cleanText(String text) {
        if (text == null || text.strip().length() < 12) throw new CustomException("请提供至少 12 个字符的有效文本");
        if (text.length() > 20_000) throw new CustomException("最多处理 20,000 个字符，请分批导入");
        return text.strip();
    }

    private static List<Fact> facts(String text) {
        LinkedHashMap<String, Fact> facts = new LinkedHashMap<>();
        String section = "核心知识";
        for (String line : text.split("\\R")) {
            line = line.strip().replaceFirst("^[-*•]\\s+", "");
            var heading = HEADING.matcher(line);
            if (heading.matches()) {
                section = clip(heading.group(1).strip(), 60);
                continue;
            }
            if (line.isBlank()) continue;
            for (String sentence : line.split("[。！？]|(?<=\\.)\\s+")) {
                sentence = sentence.strip();
                if (sentence.length() < 7) continue;
                var definition = DEFINITION.matcher(sentence);
                boolean defined = definition.matches() && !definition.group(1).contains("，");
                String term = defined ? definition.group(1).strip() : keywords(sentence);
                String description = clip(defined ? definition.group(2).strip() : sentence, 380);
                if (term.isBlank() || description.isBlank()) continue;
                facts.putIfAbsent(section + "\n" + term, new Fact(term, description, section, defined));
                if (facts.size() == 24) return new ArrayList<>(facts.values());
            }
        }
        if (facts.isEmpty()) throw new CustomException("未识别到完整语句，请加入具体说明，或使用“术语：定义”格式");
        return new ArrayList<>(facts.values());
    }

    private static String keywords(String sentence) {
        String firstClause = sentence.split("[，；、,;]")[0].strip();
        if (firstClause.contains(" ")) {
            firstClause = String.join(" ", Arrays.stream(firstClause.split("\\s+")).limit(5).toList());
        }
        return clip(firstClause, 18);
    }

    private static List<Question> makeQuestions(List<Fact> facts, List<String> types, int count, String difficulty) {
        List<Question> questions = new ArrayList<>();
        for (String type : types) {
            for (int i = 0; i < Math.min(count, facts.size()); i++) {
                int index = (types.indexOf(type) + i) % facts.size();
                questions.add(fromFact(facts.get(index), type, facts, index, difficulty));
            }
        }
        return questions;
    }

    private static Question fromFact(Fact fact, String type, List<Fact> all, int index, String difficulty) {
        Question q = new Question();
        q.setType(type);
        q.setCategory(fact.term());
        q.setDifficulty(difficulty);
        q.setScore(5);
        q.setAnalysis("资料依据：" + fact.description());
        String description = fact.description();
        String term = fact.term();
        switch (type) {
            case "单选" -> {
                q.setTitle(fact.definition() ? "关于“" + term + "”，哪项是资料中的说明？" : "关于“" + term + "”，哪项符合资料原文？");
                setChoices(q, List.of(description), all.stream().filter(f -> !f.term().equals(term)).map(Fact::description).distinct().filter(d -> !description.contains(d)).limit(3).toList(), index);
            }
            case "多选" -> {
                List<String> pieces = Arrays.stream(description.split("[，；、,;]"))
                        .map(String::strip).filter(piece -> piece.length() >= 3).distinct().limit(2).toList();
                if (pieces.size() == 2) {
                    q.setTitle("关于“" + term + "”，下列哪些要点来自资料？");
                } else {
                    q.setTitle("下列哪些是关于“" + term + "”的正确陈述？");
                    pieces = List.of(description, "本题可依据资料中的“" + term + "”作答");
                }
                List<String> other = all.stream().filter(f -> !f.term().equals(term) && !description.contains(f.description()))
                        .map(Fact::description).distinct().limit(2).toList();
                setChoices(q, pieces, other, index + 3);
            }
            case "填空", "图片" -> {
                int prefix = Math.min(6, Math.max(2, description.length() / 4));
                String answer = fact.definition() ? term : description.substring(0, prefix);
                String clue = fact.definition() ? description : "____" + description.substring(prefix);
                q.setAnswer(answer);
                if ("图片".equals(type)) {
                    q.setTitle(fact.definition() ? "读图，填写图中描述对应的术语。" : "读图，补全卡片的空白处。");
                    q.setImageText(clue);
                } else {
                    q.setTitle(fact.definition() ? "哪一术语符合以下描述？" + clue : "根据资料补全句子：" + clue);
                }
            }
            case "主观" -> {
                q.setTitle("请用自己的话概括“" + term + "”，并解释它想说明什么。");
                q.setAnswer(description);
            }
            case "解答" -> {
                q.setTitle("请根据资料说明“" + term + "”包含哪些要点，并写出你的依据。");
                q.setAnswer(description);
            }
            default -> throw new CustomException("不支持的题型");
        }
        return q;
    }

    private static void setChoices(Question q, List<String> correct, List<String> alternatives, int seed) {
        List<String> choices = new ArrayList<>(correct);
        for (String text : alternatives) if (!choices.contains(text) && choices.size() < 4) choices.add(text);
        for (String filler : List.of("资料给出了完全相反的说明", "资料未提供相关依据", "可忽略资料并任意推断")) {
            if (choices.size() < 4 && !choices.contains(filler)) choices.add(filler);
        }
        Collections.shuffle(choices, new Random(seed + 31L));
        StringBuilder answer = new StringBuilder();
        for (int i = 0; i < choices.size(); i++) if (correct.contains(choices.get(i))) answer.append((char) ('A' + i));
        q.setOptions(JSON.toJSONString(choices));
        q.setAnswer(answer.toString());
    }

    public static Question validate(Question q) {
        if (q == null || !TYPES.contains(q.getType()) || blank(q.getTitle()) || blank(q.getAnswer()) ||
                q.getTitle().length() > 1500 || q.getAnswer().length() > 2000) {
            throw new CustomException("题目类型、题干或参考答案无效");
        }
        if ("图片".equals(q.getType()) && (blank(q.getImageText()) || q.getImageText().length() > 500)) {
            throw new CustomException("图片题需提供 1–500 字的图卡内容");
        }
        if ("单选".equals(q.getType()) || "多选".equals(q.getType())) {
            List<String> options = options(q);
            String answer = letters(q.getAnswer());
            int minimum = "多选".equals(q.getType()) ? 2 : 1;
            int maximum = minimum == 1 ? 1 : options.size() - 1;
            if (options.size() < 2 || options.size() > 6 || options.stream().anyMatch(LearningQuestions::blank) ||
                    options.stream().distinct().count() != options.size() || answer.length() < minimum ||
                    answer.length() > maximum || answer.chars().anyMatch(c -> c < 'A' || c >= 'A' + options.size())) {
                throw new CustomException("选项及正确选项不匹配");
            }
            q.setAnswer(answer);
        } else q.setOptions(null);
        if (q.getScore() == null) q.setScore(5);
        if (q.getScore() < 1 || q.getScore() > 100) throw new CustomException("分值须在 1–100 之间");
        if (!"图片".equals(q.getType())) q.setImageText(null);
        if (q.getCategory() != null) q.setCategory(clip(q.getCategory(), 100));
        if (q.getDifficulty() == null || !DIFFICULTIES.contains(q.getDifficulty())) q.setDifficulty("中等");
        if (q.getAnalysis() != null) q.setAnalysis(clip(q.getAnalysis(), 2500));
        q.setId(null);
        return q;
    }

    public static View view(Question q) {
        return new View(q.getId(), q.getTitle(), q.getType(), options(q), q.getImageText(), q.getCategory(), score(q));
    }

    public static int score(Question q) {
        return q.getScore() == null ? 5 : q.getScore();
    }

    public static boolean subjective(Question q) {
        return Set.of("简答", "主观", "解答").contains(q.getType());
    }

    public static boolean correct(Question q, String answer) {
        if (blank(answer) || blank(q.getAnswer()) || subjective(q)) return false;
        if ("多选".equals(q.getType())) return letters(q.getAnswer()).equals(letters(answer));
        if ("填空".equals(q.getType()) || "图片".equals(q.getType())) {
            return Arrays.stream(q.getAnswer().split("\\|\\|")).anyMatch(value -> normalize(value).equals(normalize(answer)));
        }
        return normalize(q.getAnswer()).equals(normalize(answer));
    }

    public static List<String> options(Question q) {
        if (blank(q.getOptions())) return List.of();
        try {
            return JSON.parseArray(q.getOptions(), String.class);
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private static String letters(String input) {
        return input.strip().toUpperCase(Locale.ROOT).replaceAll("[\\s,，、]+", "").chars().sorted().distinct()
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
    }

    private static String normalize(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKC).strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static boolean blank(String text) { return text == null || text.isBlank(); }

    private static String clip(String text, int size) {
        return text.length() <= size ? text : text.substring(0, text.offsetByCodePoints(0, Math.min(size, text.codePointCount(0, text.length()))));
    }
}
