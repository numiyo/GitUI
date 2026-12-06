import com.gitui.data.Account;
import com.gitui.data.AccountStore;
import com.gitui.data.CryptoUtil;
import com.gitui.data.Db;
import com.gitui.data.SessionStore;

import java.io.File;

/** 验证登录状态记忆：只存账号标识与路径，密文留在 accounts 表。 */
public final class SessionTest {
    public static void main(String[] args) throws Exception {
        Db.init();
        String username = "smoke-" + (System.currentTimeMillis() % 100000);
        Account account = new Account();
        account.setPlatform("Gitee");
        account.setUsername(username);
        account.setAuthType(Account.AUTH_TOKEN);
        account.setSecretEnc(CryptoUtil.encrypt("dummy-token-for-session"));
        account.setSecretHash(CryptoUtil.hashSecret("dummy-token-for-session"));
        AccountStore.insert(account);

        SessionStore.save(account);
        SessionStore.rememberRepo(new File("demo/aurora-notes").getAbsoluteFile());
        System.out.println("settings.platform = " + Db.getSetting("session.platform", ""));
        System.out.println("settings.username = " + Db.getSetting("session.username", ""));
        System.out.println("settings.repo     = " + Db.getSetting("session.repo", ""));

        Account restored = SessionStore.restore();
        System.out.println("restored = " + (restored == null ? "null"
                : restored.getPlatform() + "/" + restored.getUsername()));
        System.out.println("解密后令牌 = " + (restored == null ? "-" : restored.getPlainSecret()));
        System.out.println("lastRepo = " + SessionStore.lastRepo());
        SessionStore.clear();
        System.out.println("清除后 restore = " + SessionStore.restore());
        System.exit(0);
    }
}
