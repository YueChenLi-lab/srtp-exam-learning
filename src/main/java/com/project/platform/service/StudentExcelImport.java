package com.project.platform.service;

import com.project.platform.entity.Student;
import com.project.platform.exception.CustomException;
import com.project.platform.mapper.StudentMapper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.*;

@Service
public class StudentExcelImport {
    private static final int MAX_ROWS = 1000;
    private static final long MAX_SIZE = 5 * 1024 * 1024;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final List<String> HEADERS = List.of("学号", "姓名", "用户名", "班级", "手机号", "邮箱", "初始密码", "状态");
    private final StudentMapper mapper;
    private final JdbcTemplate jdbc;

    public StudentExcelImport(StudentMapper mapper, JdbcTemplate jdbc) {
        this.mapper = mapper;
        this.jdbc = jdbc;
    }

    public record RowResult(int row, String studentNo, String username, String status, String detail, String temporaryPassword) {}
    public record Report(int imported, int skipped, int invalid, List<RowResult> rows) {}

    public synchronized Report importFile(MultipartFile file) {
        String name = Objects.toString(file.getOriginalFilename(), "").toLowerCase(Locale.ROOT);
        if (file.isEmpty() || file.getSize() > MAX_SIZE || !(name.endsWith(".xls") || name.endsWith(".xlsx"))) {
            throw new CustomException("请选择不超过 5 MB 的 .xls 或 .xlsx 文件");
        }
        List<RowResult> results = new ArrayList<>();
        int imported = 0, skipped = 0, invalid = 0;
        try (var stream = file.getInputStream(); Workbook workbook = WorkbookFactory.create(stream)) {
            if (workbook.getNumberOfSheets() == 0) throw new CustomException("Excel 没有可读工作表");
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet.getPhysicalNumberOfRows() < 2) throw new CustomException("首张工作表须包含表头和至少一行学生");
            int headerIndex = sheet.getFirstRowNum();
            if (sheet.getLastRowNum() - headerIndex > MAX_ROWS) throw new CustomException("每次最多导入 1,000 行");
            DataFormatter formatter = new DataFormatter(Locale.ROOT);
            Map<String, Integer> columns = new HashMap<>();
            for (Cell cell : sheet.getRow(headerIndex)) {
                String key = header(formatter.formatCellValue(cell));
                if (key != null && columns.putIfAbsent(key, cell.getColumnIndex()) != null) {
                    throw new CustomException("表头重复：" + key);
                }
            }
            if (!columns.keySet().containsAll(List.of("学号", "姓名"))) throw new CustomException("首行必须包含学号和姓名");
            Set<String> existingNos = new HashSet<>();
            jdbc.queryForList("SELECT student_no FROM student WHERE student_no IS NOT NULL", String.class)
                    .forEach(value -> existingNos.add(value.strip().toLowerCase(Locale.ROOT)));
            for (int i = headerIndex + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String studentNo = "", username = "";
                try {
                    Map<String, String> values = new HashMap<>();
                    for (var column : columns.entrySet()) {
                        Cell cell = row.getCell(column.getValue(), Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                        if (cell != null && cell.getCellType() == CellType.FORMULA) throw new IllegalArgumentException("导入列不能包含公式，请粘贴为值");
                        values.put(column.getKey(), cell == null ? "" : formatter.formatCellValue(cell).strip());
                    }
                    if (values.values().stream().allMatch(String::isEmpty)) continue;
                    studentNo = field(values, "学号", 50, true);
                    String nickname = field(values, "姓名", 50, true);
                    username = field(values, "用户名", 50, false);
                    if (username.isEmpty()) username = studentNo;
                    String className = field(values, "班级", 100, false);
                    String phone = field(values, "手机号", 20, false);
                    String email = field(values, "邮箱", 100, false);
                    String password = field(values, "初始密码", 100, false);
                    String status = field(values, "状态", 10, false);
                    if (!status.isEmpty() && !Set.of("启用", "禁用").contains(status)) throw new IllegalArgumentException("状态应为启用或禁用");
                    if (!email.isEmpty() && !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw new IllegalArgumentException("邮箱格式无效");
                    String normalized = studentNo.toLowerCase(Locale.ROOT);
                    if (existingNos.contains(normalized) || mapper.selectByUserName(username) != null) {
                        skipped++;
                        results.add(new RowResult(i + 1, studentNo, username, "skipped", "学号或用户名已存在", null));
                        continue;
                    }
                    String temporary = password.isEmpty() ? temporaryPassword() : null;
                    Student student = new Student();
                    student.setStudentNo(studentNo);
                    student.setNickname(nickname);
                    student.setUsername(username);
                    student.setClassName(className);
                    student.setTel(phone.isEmpty() ? null : phone);
                    student.setEmail(email.isEmpty() ? null : email);
                    student.setPassword(temporary == null ? password : temporary);
                    student.setStatus(status.isEmpty() ? "启用" : status);
                    try {
                        mapper.insert(student);
                    } catch (DuplicateKeyException e) {
                        skipped++;
                        results.add(new RowResult(i + 1, studentNo, username, "skipped", "用户名已存在", null));
                        continue;
                    }
                    existingNos.add(normalized);
                    imported++;
                    results.add(new RowResult(i + 1, studentNo, username, "imported", "已导入", temporary));
                } catch (IllegalArgumentException e) {
                    invalid++;
                    results.add(new RowResult(i + 1, studentNo, username, "invalid", e.getMessage(), null));
                }
            }
        } catch (IOException | org.apache.poi.EncryptedDocumentException e) {
            throw new CustomException("无法读取 Excel，请确认文件未加密且格式正确");
        }
        if (results.isEmpty()) throw new CustomException("没有找到有效数据行");
        return new Report(imported, skipped, invalid, results);
    }

    public byte[] template() throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("学生导入");
            Row headers = sheet.createRow(0);
            CellStyle text = workbook.createCellStyle();
            text.setDataFormat(workbook.createDataFormat().getFormat("@"));
            for (int i = 0; i < HEADERS.size(); i++) {
                headers.createCell(i).setCellValue(HEADERS.get(i));
                sheet.setColumnWidth(i, 18 * 256);
                sheet.setDefaultColumnStyle(i, text);
            }
            sheet.createFreezePane(0, 1);
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private static String field(Map<String, String> values, String key, int limit, boolean required) {
        String value = values.getOrDefault(key, "");
        if (required && value.isBlank()) throw new IllegalArgumentException(key + "不能为空");
        if (value.length() > limit) throw new IllegalArgumentException(key + "最多 " + limit + " 个字符");
        return value;
    }

    private static String header(String value) {
        return switch (value.strip().toLowerCase(Locale.ROOT).replaceAll("[\\s_-]+", "")) {
            case "学号", "studentno", "studentid" -> "学号";
            case "姓名", "昵称", "学生姓名", "name", "nickname" -> "姓名";
            case "用户名", "账号", "username" -> "用户名";
            case "班级", "class", "classname" -> "班级";
            case "手机号", "电话", "phone", "tel" -> "手机号";
            case "邮箱", "电子邮箱", "email" -> "邮箱";
            case "初始密码", "密码", "password" -> "初始密码";
            case "状态", "status" -> "状态";
            default -> null;
        };
    }

    private static String temporaryPassword() {
        byte[] bytes = new byte[12];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
