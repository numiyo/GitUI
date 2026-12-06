package com.gitui.core;

import com.gitui.data.Account;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import org.eclipse.jgit.transport.JschConfigSessionFactory;
import org.eclipse.jgit.transport.OpenSshConfig;
import org.eclipse.jgit.transport.SshSessionFactory;
import org.eclipse.jgit.util.FS;

import java.io.File;

/**
 * SSH 私钥认证支持（JSch）。
 */
public final class SshSupport {

    private static String installedKey;

    private SshSupport() {
    }

    public static synchronized void install(Account account) {
        if (account == null || !account.isSsh()) {
            return;
        }
        final String keyPath = account.getSshKeyPath();
        if (keyPath == null || keyPath.trim().isEmpty()) {
            throw new GitException("SSH 认证需要指定私钥文件路径。");
        }
        if (!new File(keyPath).isFile()) {
            throw new GitException("SSH 私钥文件不存在：" + keyPath);
        }
        final String passphrase = account.getPassphrase() == null ? "" : account.getPassphrase();
        String signature = keyPath + "|" + passphrase.hashCode();
        if (signature.equals(installedKey)) {
            return;
        }

        JschConfigSessionFactory factory = new JschConfigSessionFactory() {
            @Override
            protected void configure(OpenSshConfig.Host host, Session session) {
                session.setConfig("StrictHostKeyChecking", "no");
            }

            @Override
            protected JSch createDefaultJSch(FS fs) throws JSchException {
                JSch jsch = super.createDefaultJSch(fs);
                if (passphrase.isEmpty()) {
                    jsch.addIdentity(keyPath);
                } else {
                    jsch.addIdentity(keyPath, passphrase);
                }
                return jsch;
            }
        };
        SshSessionFactory.setInstance(factory);
        installedKey = signature;
    }
}
