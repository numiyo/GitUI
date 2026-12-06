import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.data.Db;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** 用 GitService 本身跑三种上传场景，验证认证与远程地址的关系。 */
public final class PushFlowTest {

    private static String token;

    public static void main(String[] args) throws Exception {
        token = args.length > 0 ? args[0] : "";
        try {
            Db.init();
        } catch (Exception ignored) {
            System.out.println("(数据库被主程序占用，跳过日志表)");
        }
        String suffix = String.valueOf(System.currentTimeMillis() % 100000);
        System.out.println("令牌探测(真)：" + com.gitui.core.CredentialProbe.check(account(Account.AUTH_TOKEN, token)));
        System.out.println("令牌探测(123)：" + com.gitui.core.CredentialProbe.check(account(Account.AUTH_TOKEN, "123")));
        run("A 正确的 Gitee 令牌 + Gitee 远程",
                "https://gitee.com/numiyo/gitui-smoke.git", account(Account.AUTH_TOKEN, token), suffix);
        run("B 错误的令牌（模拟密码登录）",
                "https://gitee.com/numiyo/gitui-smoke.git", account(Account.AUTH_TOKEN, "numiyo@163.com"), suffix);
        run("C Gitee 令牌 + GitHub 远程（你现在的状态）",
                "https://github.com/numiyo/Hotel-Management-System-C-Cpp-version.git",
                account(Account.AUTH_TOKEN, token), suffix);
        System.exit(0);
    }

    private static Account account(String type, String secret) {
        Account account = new Account();
        account.setPlatform("Gitee");
        account.setUsername("numiyo");
        account.setAuthType(type);
        account.setPlainSecret(secret);
        return account;
    }

    private static void run(String title, String remote, Account account, String suffix) {
        System.out.println("\n=== " + title + " ===");
        try {
            File dir = Files.createTempDirectory("pushflow-" + suffix).toFile();
            GitService git = GitService.init(dir, account);
            Files.write(new File(dir, "README.md").toPath(),
                    ("# case " + suffix + "\n").getBytes(StandardCharsets.UTF_8));
            git.stageAll();
            String hash = git.commit("test: " + title, false);
            git.setRemoteUrl(remote);
            long started = System.currentTimeMillis();
            String result = git.push(false, null);
            System.out.println("推送返回：" + mask(result));
            System.out.println("耗时 " + (System.currentTimeMillis() - started) + " ms");
        } catch (Exception e) {
            String message = e.getMessage() == null ? e.toString() : e.getMessage();
            System.out.println("失败：" + mask(message).replace('\n', ' '));
        }
    }

    private static String mask(String text) {
        return text == null ? "" : text.replace(token, "***");
    }
}
