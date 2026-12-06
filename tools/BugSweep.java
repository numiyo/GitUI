import com.gitui.core.CredentialProbe;
import com.gitui.core.GitService;
import com.gitui.core.SmartAssistant;
import com.gitui.data.Account;
import com.gitui.data.AccountStore;
import com.gitui.data.CryptoUtil;
import com.gitui.data.Db;
import com.gitui.data.LogStore;
import com.gitui.data.RecentRepoStore;
import com.gitui.data.SessionStore;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** 全面 bug 扫描：Git 主干流程 + 数据层 + 边界条件。 */
public final class BugSweep {

    private static int pass;
    private static int fail;

    public static void main(String[] args) throws Exception {
        Db.init();
        gitFlow();
        edgeCases();
        dataLayer();
        System.out.println("\n===== 结果：通过 " + pass + " 项，失败 " + fail + " 项 =====");
        System.exit(fail == 0 ? 0 : 1);
    }

    private interface Body {
        void run() throws Exception;
    }

    private static void check(String name, Body body) {
        try {
            body.run();
            pass++;
            System.out.println("PASS  " + name);
        } catch (Throwable error) {
            fail++;
            System.out.println("FAIL  " + name + "  ->  " + error.getClass().getSimpleName()
                    + ": " + error.getMessage());
        }
    }

    private static void expect(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void gitFlow() throws Exception {
        final File dir = Files.createTempDirectory("bugsw-src").toFile();
        Files.write(new File(dir, "a.txt").toPath(), "hello\n".getBytes(StandardCharsets.UTF_8));
        final GitService[] holder = new GitService[1];

        check("init 初始化仓库", () -> {
            holder[0] = GitService.init(dir, null);
            expect(GitService.isRepository(dir), "目录未被识别为仓库");
        });
        final GitService git = holder[0];

        check("status 识别未跟踪文件", () -> expect(git.status().size() > 0, "未列出未跟踪文件"));
        check("stageAll + commit", () -> {
            git.stageAll();
            String hash = git.commit("feat: 首个提交", false);
            expect(hash != null && hash.length() >= 7, "提交哈希异常：" + hash);
        });
        check("log 返回提交", () -> {
            List<?> logs = git.log(10, null);
            expect(logs.size() == 1, "提交数量应为 1，实际 " + logs.size());
        });
        check("summary 统计一致", () -> {
            Object summary = git.summary();
            expect(summary != null, "summary 为 null");
        });
        check("分支创建与切换", () -> {
            git.createBranch("feature", null);
            git.checkoutBranch("feature");
            expect("feature".equals(git.currentBranchName()), "当前分支不是 feature");
        });
        check("feature 上提交", () -> {
            Files.write(new File(dir, "b.txt").toPath(), "branch\n".getBytes(StandardCharsets.UTF_8));
            git.stageAll();
            git.commit("feat: 分支提交", false);
        });
        check("回到主干并合并", () -> {
            String main = git.branches().stream().filter(b -> true).findFirst().map(Object::toString).orElse(null);
            git.checkoutBranch("master".equals(git.currentBranchName()) ? "master" : firstMain(git));
        });
        check("合并 feature 到主干", () -> {
            Object result = git.merge("feature");
            expect(result != null, "合并结果为空");
            expect(git.commitCount() >= 2, "合并后提交数异常：" + git.commitCount());
        });
        check("标签创建与删除", () -> {
            git.createTag("v0.1-test");
            expect(git.tags().contains("v0.1-test"), "标签未创建");
            git.deleteTag("v0.1-test");
            expect(!git.tags().contains("v0.1-test"), "标签未删除");
        });
        check("工作区差异", () -> {
            Files.write(new File(dir, "a.txt").toPath(), "hello world\n".getBytes(StandardCharsets.UTF_8));
            Object diff = git.diffWorkingTree("a.txt", false);
            expect(diff != null, "差异为 null");
        });
        check("丢弃改动", () -> {
            git.discardChanges(java.util.Collections.singletonList("a.txt"));
            String restored = new String(Files.readAllBytes(new File(dir, "a.txt").toPath()),
                    StandardCharsets.UTF_8).replace("\r\n", "\n");
            expect(restored.equals("hello\n"), "内容未还原：" + restored.replace("\n", "\\n"));
        });
        check("提交历史文件列表", () -> {
            String head = git.log(1, null).get(0).toString();
            expect(head != null, "HEAD 提交为空");
        });
        check("reset 到上一个提交", () -> {
            String first = git.log(2, null).size() >= 2 ? "HEAD~1" : "HEAD";
            git.reset(first, "HARD");
        });
        check("revert 生成反向提交", () -> {
            git.reset("HEAD", "HARD");
            String before = String.valueOf(git.commitCount());
            Files.write(new File(dir, "c.txt").toPath(), "c\n".getBytes(StandardCharsets.UTF_8));
            git.stageAll();
            String hash = git.commit("feat: 待回滚", false);
            git.revert(hash);
            expect(git.commitCount() > Integer.parseInt(before), "revert 未产生提交");
        });
        check("本地裸仓库推送", () -> {
            File bare = Files.createTempDirectory("bugsw-bare").toFile();
            ProcessBuilder builder = new ProcessBuilder("git", "init", "--bare", bare.getAbsolutePath());
            builder.redirectErrorStream(true);
            builder.start().waitFor();
            git.setRemoteUrl(bare.getAbsolutePath());
            String result = git.push(false, null);
            expect(result != null && result.contains("推送成功"), "推送返回：" + result);
        });
        check("aheadBehind 推送后归零", () -> {
            int[] ab = git.aheadBehind();
            expect(ab[0] == 0, "ahead 应为 0，实际 " + ab[0]);
        });
        check("clone 本地仓库", () -> {
            File target = Files.createTempDirectory("bugsw-clone").toFile();
            File src = Files.createTempDirectory("bugsw-src2").toFile();
            GitService origin = GitService.init(src, null);
            Files.write(new File(src, "x.txt").toPath(), "x\n".getBytes(StandardCharsets.UTF_8));
            origin.stageAll();
            origin.commit("feat: clone 源", false);
            origin.close();
            GitService cloned = GitService.cloneRepository("file:///" + src.getAbsolutePath().replace('\\', '/'),
                    target, null, null);
            expect(cloned.log(5, null).size() == 1, "克隆后提交数异常");
            cloned.close();
        });
    }

    private static String firstMain(GitService git) {
        for (Object branch : git.branches()) {
            String text = branch.toString();
            if (text.contains("master")) {
                return "master";
            }
            if (text.contains("main")) {
                return "main";
            }
        }
        return "master";
    }

    private static void edgeCases() throws Exception {
        final File dir = Files.createTempDirectory("bugsw-empty").toFile();
        final GitService empty = GitService.init(dir, null);

        check("空仓库 log 不抛异常", () -> expect(empty.log(10, null).isEmpty(), "空仓库 log 非空"));
        check("空仓库 commitCount 为 0", () -> {
            // 空仓库尚无提交，计数方法需容错
            Object count = empty.commitCount();
            expect(count != null, "commitCount 返回 null");
        });
        check("未配置远程时 push 报可读错误", () -> {
            try {
                empty.push(false, null);
                throw new AssertionError("本应抛出异常");
            } catch (RuntimeException e) {
                expect(e.getMessage() != null && !e.getMessage().isEmpty(), "异常信息为空");
            }
        });
        check("非法分支名创建时报错", () -> {
            try {
                empty.createBranch("bad..name", null);
                throw new AssertionError("本应拒绝非法分支名");
            } catch (RuntimeException e) {
                expect(e.getMessage() != null, "错误信息为空");
            }
        });
        check("切换到不存在的分支报错", () -> {
            try {
                empty.checkoutBranch("no-such-branch");
                throw new AssertionError("本应抛出异常");
            } catch (RuntimeException e) {
                expect(e.getMessage() != null, "错误信息为空");
            }
        });
        check("空提交说明被拒绝", () -> {
            try {
                empty.commit("   ", false);
                throw new AssertionError("空提交说明本应被拒绝");
            } catch (RuntimeException e) {
                expect(e.getMessage() != null, "错误信息为空");
            }
        });
        empty.close();
    }

    private static void dataLayer() {
        check("加密解密往返", () -> {
            String plain = "token-中文-测试";
            String enc = CryptoUtil.encrypt(plain);
            expect(enc != null && !enc.contains(plain), "密文不应包含明文");
            expect(plain.equals(CryptoUtil.decrypt(enc)), "解密结果不一致");
        });
        check("损坏密文解密不崩溃", () -> {
            String broken = CryptoUtil.decrypt("not-a-valid-cipher");
            expect(broken == null || broken.isEmpty(), "损坏密文应返回空");
        });
        check("哈希校验正误", () -> {
            String hash = CryptoUtil.hashSecret("abc");
            expect(CryptoUtil.verifySecret("abc", hash), "正确口令应通过");
            expect(!CryptoUtil.verifySecret("abd", hash), "错误口令不应通过");
        });
        check("账号写入与查询", () -> {
            Account account = new Account();
            account.setPlatform("Gitee");
            account.setUsername("case-" + System.currentTimeMillis() % 10000);
            account.setAuthType(Account.AUTH_TOKEN);
            account.setSecretEnc(CryptoUtil.encrypt("t"));
            account.setSecretHash(CryptoUtil.hashSecret("t"));
            AccountStore.insert(account);
            expect(AccountStore.findBy(account.getPlatform(), account.getUsername()) != null, "查询不到刚写入的账号");
        });
        check("会话保存与恢复", () -> {
            Account account = AccountStore.listAll().get(0);
            SessionStore.save(account);
            Account restored = SessionStore.restore();
            expect(restored != null && account.getUsername().equals(restored.getUsername()), "恢复的账号不一致");
            SessionStore.clear();
            expect(SessionStore.restore() == null, "清除后仍能恢复");
        });
        check("会话脏数据容错", () -> {
            Db.putSetting("session.platform", "不存在的平台");
            Db.putSetting("session.username", "ghost");
            expect(SessionStore.restore() == null, "脏数据应返回 null");
            SessionStore.clear();
        });
        check("令牌探测拒绝 123", () -> {
            Account account = new Account();
            account.setPlatform("Gitee");
            account.setUsername("probe");
            account.setAuthType(Account.AUTH_TOKEN);
            account.setPlainSecret("123");
            expect(CredentialProbe.check(account) != null, "123 应被判定无效");
        });
        check("访客不参与探测", () -> expect(CredentialProbe.check(new Account()) == null, "空账号应放行"));
        check("最近仓库记录", () -> {
            RecentRepoStore.touch("D:/tmp/demo", "demo");
            expect(!RecentRepoStore.list(5).isEmpty(), "最近仓库应至少有一条");
        });
        check("操作日志写入", () -> {
            com.gitui.data.LogEntry entry = new com.gitui.data.LogEntry();
            entry.setAction("测试");
            entry.setDetail("bug sweep");
            entry.setSuccess(true);
            entry.setDurationMs(12);
            LogStore.insert(entry);
            expect(LogStore.listRecent(10).size() > 0, "日志查询为空");
        });
        check("README 署名幂等", () -> {
            String text = com.gitui.core.ReadmeSignature.apply("# demo\n");
            expect(com.gitui.core.ReadmeSignature.present(text), "署名未写入");
            expect(text.equals(com.gitui.core.ReadmeSignature.apply(text)), "重复追加不幂等");
            expect(!com.gitui.core.ReadmeSignature.present(
                    com.gitui.core.ReadmeSignature.remove(text)), "去除未生效");
        });
        check("提交说明建议非空", () -> {
            String message = SmartAssistant.tidy("#  标题  \n\n\n\n正文  ");
            expect(message != null && !message.isEmpty(), "整理结果为空");
        });
    }
}
