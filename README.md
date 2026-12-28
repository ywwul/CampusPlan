# CampusPlan——课表与学习任务管理系统

> 《Java程序设计》期末大作业  
> 作品名称：CampusPlan——课表与学习任务管理系统  
> 组号：3  
> 成员：  
> 尚贤康 2025210401026 计253  
> 周朝红 2025210402062 计253  
> 林子豪 2025210402041 计253

## 1. 项目简介

CampusPlan 是一个面向在校大学生的**单机桌面小工具**，用于统一管理个人课程表和学习任务：

- 录入课程时立即检查“同一天 + 节次重叠 + 有共同上课周”的时间冲突；
- 按周查看课表，自动处理单双周和起止周；
- 管理作业 / 考试任务，按截止时间或优先级排序，标出逾期、24h、72h 状态；
- 后台线程每 30 秒扫描一次，临近截止或逾期时弹窗提醒；
- 所有数据保存在本地 `data/` 目录，不依赖数据库和网络；
- 支持课程 / 任务 CSV 导出和统计面板。

项目只使用 JDK 自带库（Swing、集合、IO、多线程等），没有第三方依赖。

## 2. 功能清单

| 模块 | 功能 |
|---|---|
| 课程管理 | 增删改查；编号唯一；周次 / 节次 / 星期校验；单双周 / 起止周；冲突检测 |
| 周课表 | 第 1–20 周切换；过滤指定周课程；按星期 → 节次 → 课程名排序；每天第 1–12 节，12×7 周视图 |
| 学习任务 | 作业 / 考试；增删；完成切换；按截止时间 / 优先级排序；逾期与临近状态着色 |
| 后台提醒 | 每 30 秒扫描；24h / 1h / 已逾期三级提醒；同一任务同一级别只提醒一次 |
| 持久化与导出 | `data/courses.dat`、`data/tasks.dat` 自动保存；重启恢复；课程 / 任务 CSV 导出 |
| 统计与演示 | 课程数、本周课时、任务完成率、逾期数；`文件 → 载入演示数据` 一键补充示例数据 |

## 3. 运行方式

### 环境

- JDK 17 或以上（本机使用 JDK 21）；
- 不需要额外安装数据库或第三方库。

### 方式一：IDEA（推荐）

1. 用 IDEA 打开 `CampusPlan` 目录；
2. 把 `src` 标记为 Sources Root，Project SDK 选 JDK 17+；
3. 运行 `com.campusplan.Main`；
4. **建议把 Run Configuration 的 Working directory 设为 `CampusPlan` 项目根目录**，这样 `data/`、`exports/` 会生成在项目根目录下。

### 方式二：Windows 命令行

在 `CampusPlan` 目录下双击 `run.bat`，或：

```bat
run.bat
```

脚本会自动编译 `src` 下所有 Java 文件，然后启动图形界面。需要本机 `javac` 在 PATH 中；如果设置了 `JAVA_HOME` 但没有把 JDK 加入 PATH，脚本会尝试使用 `JAVA_HOME\bin`。

首次启动时还没有数据，可以从 `文件 → 载入演示数据` 补充示例课程和任务，也可以按设计文档附录 B 手工录入。

### 数据文件位置

| 路径 | 内容 |
|---|---|
| `data/courses.dat` | 课程列表（Java 序列化） |
| `data/tasks.dat` | 任务列表（Java 序列化） |
| `exports/courses.csv` | 课程 CSV 导出 |
| `exports/tasks.csv` | 任务 CSV 导出 |

如果修改了模型类字段导致旧 `.dat` 无法读取，程序会把原文件备份为 `.bak` 再以空数据启动。开发期间也可以直接删除 `data/` 下的 `.dat` 重新开始。

## 4. 演示数据

菜单 `文件 → 载入演示数据` 会补充：

- C001 高等数学（周一 1-2 节，1–16 周，单周）
- C002 大学英语（周一 1-2 节，1–16 周，双周）
- C003 数据结构（周二 3-4 节，1–16 周，全周）
- C004 体育（周三 1-2 节，1–8 周，全周）
- 4 个示例任务：已逾期、50 分钟后截止、明天截止、4 天后考试

课程按编号去重；只有当前没有任何任务时才会添加示例任务。载入后，临近截止或逾期的任务会在 30 秒内触发提醒弹窗，这属于预期行为。

如果要演示冲突，可以再手工添加一门“C099 操作系统”（周二 3-4 节，1–16 周全周），它应与 C003 冲突。注意不要真的保存 C099，以便保持演示数据干净。

## 5. 目录结构

```text
CampusPlan/
├─ src/com/campusplan/
│  ├─ Main.java                 入口：加载数据、创建服务、启动界面
│  ├─ model/                    Course、TimeSlot、WeekType、Semester、Task 及子类
│  ├─ service/                  ScheduleService、TaskService、ReminderService、导出、演示数据
│  ├─ repo/                     DataRepository、FileRepository
│  ├─ exception/                ConflictException、DataAccessException
│  ├─ util/                     CsvUtil
│  └─ ui/                       MainFrame、四个面板、UiUtils
├─ test/com/campusplan/         不依赖 JUnit 的冒烟测试
├─ data/                        运行期生成
├─ exports/                     运行期生成
├─ README.md
├─ run.bat
└─ test.bat
```

## 6. 测试

### 手工测试

- 新增周五第 10–12 节的课程，确认课表连续显示三格，切换到不上课的周次后这三格清空。
- 同一周周五第 12 节再排课应提示冲突。输入第 0 节或第 13 节应被拒绝。

按设计文档第 8 章的用例测试，重点覆盖：

- 单双周同一时间段不冲突；
- 全周课程与已有课程冲突；
- 重复课程编号；
- 修改课程不与自己冲突；
- 周次区间不重叠；
- 非法输入（非数字、起止周颠倒、空课程名、非法时间格式）；
- 任务排序、逾期 / 24h 状态；
- 提醒只弹一次、完成后不再提醒；
- 关闭重启后数据仍在、CSV 导出中文正常。

### 自动冒烟测试

在 `CampusPlan` 目录下双击 `test.bat`，或手动执行：

```bat
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
dir /s /b test\*.java > test-sources.txt
javac -encoding UTF-8 -cp out -d test-out @test-sources.txt
java -cp "out;test-out" com.campusplan.ServiceSmokeTest
java "-Djava.awt.headless=true" -cp "out;test-out" com.campusplan.UiPanelSmokeTest
```

测试覆盖：周次/单双周判断、时间重叠、课程冲突、课程持久化、任务排序、完成率、提醒去重、CSV、演示数据、四个界面面板的初始化；`MainFrameSmokeTest` 会尝试创建主窗口（没有桌面环境时自动跳过）。

## 7. 课程知识点

- **封装**：模型字段私有，通过 getter/setter 访问，校验放在 setter / 构造方法里；
- **继承与多态**：`Task` 抽象父类 → `HomeworkTask` / `ExamTask`，`getTypeLabel()` 由子类实现；
- **抽象类与接口**：抽象类 `Task`；接口 `Exportable`、`DataRepository`、`ReminderListener`；
- **集合框架**：`ArrayList`、`Collections.sort`、`Set` 去重；
- **集合泛型**：`List<Course>`、`List<Task>`；
- **异常处理**：`ConflictException`、`DataAccessException`，try-with-resources；
- **IO**：对象序列化、CSV 导出（UTF-8 BOM）；
- **多线程**：`Thread + Runnable + Thread.sleep` + `SwingUtilities.invokeLater`；
- **GUI**：Swing 四页签、JTable、JOptionPane、菜单；
- **枚举与比较器**：`WeekType`、`Comparable<Course>`、`Comparator`。

程序入口为 Main.java。文件读写分为 loadCourses、saveCourses、loadTasks、saveTasks 四个方法。

## 8. 已知限制

- 单机单用户，没有登录和多用户任务归属；
- 使用 Java 对象序列化存储，类结构变化时旧数据可能无法读取；已做 `.bak` 备份；
- 保存不是原子写，写入过程中断电可能损坏 `.dat`；
- 提醒依赖程序处于运行状态；
- 没有 JUnit 自动化测试，当前测试是 main 方法的冒烟测试；
- 没有操作日志、任务编辑、系统托盘通知等 P1/P2 功能。
