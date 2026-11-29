# SRTP 考试与资料练习系统

Vue 3、Spring Boot 和 MySQL 项目。管理员可管理题库与考试，学生可参加考试、按上传资料练习，以及重做错题。

> 这是我做的第一个项目。第一版是我从零一点点手搓出来的，最后以 Demo 的形式交付给了浦东电力公司。后来，我在第一版的基础上借助 AI 打磨细节、补齐功能，慢慢做成了现在这个版本。
>
> 也是因为这个项目，我在本科阶段认识了一位我很敬重、也很喜欢的老师。我也因此加入了能源大数据课题组，遇见了许多温暖、有爱的老师和同门。这些缘分，是我当初做项目时没有想到的收获，也是我一直珍惜它的原因。
>
> 它或许算不上我的代表作，却是我最重要的作品。那时熬夜敲下那几行代码，满脑子只想着怎么让程序跑起来。谁能想到，后来再读到它们，那些当时以为很平常的深夜，还有第一次把项目交到别人手里时的忐忑，竟然都能想起来。原来几行代码能留住这么多感情，也能成为一段故事的开头。

| 入口 | 功能 |
| --- | --- |
| 管理端 → 从文本出题 | 粘贴参考资料，生成单选、多选、填空、图片、主观和解答题，预览后可保存到题库。图片题使用由文字生成的 SVG 图卡。 |
| 管理端 → Excel 导入学生 | 下载模板，导入 .xlsx 或 .xls 的第一张工作表。学号和姓名必填，已有学号或用户名会跳过。 |
| 学生端 → 资料练习 | 导入 UTF-8 TXT、Markdown、DOCX 或文字型 PDF。按章节提取知识点，并标出术语间的提及关系。 |
| 学生端 → 错题本 | 记录考试与练习中的客观题错误，重做后更新掌握状态。练习解答题可对照参考答案自评。 |

## 首次启动

需要 Java 17、Node.js 20、MySQL 8。只有从源码构建时需要 Maven 3.9。

1. 在 MySQL 新建空库 project，字符集 utf8mb4，将 project0322.sql 导入该库。脚本会重建同名基础表。升级旧项目时沿用现有库，应用启动时会自动增加练习、错题和图卡相关表与字段。
2. 在 PowerShell 中设置连接和首次登录信息。将示例值替换为实际值。

       $env:DB_USERNAME = 'MySQL 用户名'
       $env:DB_PASSWORD = 'MySQL 密码'
       $env:INITIAL_ADMIN_PASSWORD = '设置一个12到25字符的独立密码'
       # 数据库名或地址与默认值不同时，设置下面的变量
       # $env:DB_URL = 'jdbc:mysql://localhost:3306/project?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'

3. 使用本地运行包时，在同一窗口执行 **powershell -ExecutionPolicy Bypass -File .\start.ps1**，打开 [本地页面](http://127.0.0.1:5173)。首次在空库启动会创建名为 **admin** 的管理员，之后可关闭 INITIAL_ADMIN_PASSWORD 设置。
4. 从 GitHub 克隆源码时，在项目根目录运行 **mvn -DskipTests package**，再运行 **java -jar target/template.jar**。另开终端进入 web，运行 **npm ci** 和 **npm run dev**，然后打开同一个页面。生产前端构建命令为 **npm run build-prod**。

默认使用本机端口 1000 和 5173。可配置 JWT_SECRET，至少 32 个 UTF-8 字节。未配置时，每次启动随机生成签名密钥。

## 导入与判分

- Excel 文件最多 5 MB、1,000 行。学号与手机号建议设为文本。初始密码留空时，系统生成随机密码，并仅在本次导入结果中显示。当前账号模块沿用旧项目的密码存储方式。
- 资料文件最多 8 MB，PDF 最多 100 页，最多提取 20,000 个字符。扫描件没有文字层时需先做 OCR。用标题和“术语：定义”排版有助于提取知识点。
- 本地出题依据资料原句，资料不足时可能少于请求数量。管理员选用 DeepSeek 出题时需配置 DEEPSEEK_API_KEY，参考文本会发送给所配置服务。DEEPSEEK_API_URL 和 DEEPSEEK_MODEL 可选。学生资料练习在本地处理。
- 交卷后由后端给客观题计分。填空和图片题用两条竖线分隔多个可接受答案。主观和解答题在考试中需管理员评分，练习中可自评。
- 仓库包含表结构和演示题库，实际账号、提交记录及原上传文件均已清理。

## HTTP 接口

前端以 /api 为前缀代理下列后端路径，认证请求使用 token 请求头。

| 方法和路径 | 角色与用途 |
| --- | --- |
| POST /learning/questions/generate | 管理员。JSON 字段为 text、types、perType、difficulty、engine。出题方式为 local 或 ai。 |
| POST /learning/questions/save | 管理员。提交选中的题目 JSON 数组。 |
| GET /student/importTemplate | 管理员。下载 Excel 模板。 |
| POST /student/importExcel | 管理员。multipart 字段 file，返回逐行结果。 |
| POST /practice/import | 学生。multipart 字段 file，返回图谱及练习。 |
| GET /practice、/practice/{id} | 学生。打开自己的练习资料。 |
| POST /practice/{id}/questions/{questionId}/answer | 学生。提交 answer，解答题自评时可加 selfCorrect。 |
| GET /wrong-book | 学生。可按 filter=all/open/mastered 筛选，使用 offset 分页。 |
| POST /wrong-book/{id}/retry、DELETE /wrong-book/{id} | 学生。重做或移除自己的错题。 |
