import com.gitui.core.RemoteRepoApi;
import com.gitui.data.Account;

/** 验证「创建/复用远程仓库」：对已存在的仓库应直接返回地址而不重复创建。 */
public final class RemoteRepoTest {
    public static void main(String[] args) {
        Account gitee = new Account();
        gitee.setPlatform("Gitee");
        gitee.setUsername("numiyo");
        gitee.setAuthType(Account.AUTH_TOKEN);
        gitee.setPlainSecret(args[0]);
        System.out.println("Gitee supported=" + RemoteRepoApi.supported(gitee));
        try {
            System.out.println("Gitee 已有仓库 -> " + RemoteRepoApi.ensure(gitee, "gitui-smoke", true));
        } catch (Exception e) {
            System.out.println("Gitee 失败: " + e.getMessage());
        }

        Account gh = new Account();
        gh.setPlatform("GitHub");
        gh.setUsername("numiyo");
        gh.setAuthType(Account.AUTH_TOKEN);
        gh.setPlainSecret(args[1]);
        System.out.println("GitHub supported=" + RemoteRepoApi.supported(gh));
        try {
            System.out.println("GitHub 已有仓库 -> " + RemoteRepoApi.ensure(gh, "gitui-smoke-gh", true));
        } catch (Exception e) {
            System.out.println("GitHub 失败: " + e.getMessage());
        }

        Account guest = new Account();
        System.out.println("访客 supported=" + RemoteRepoApi.supported(guest));
        System.exit(0);
    }
}
