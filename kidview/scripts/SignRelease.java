import java.nio.file.*;
import java.security.*;
import java.util.*;

// Run only by release.ps1. Nothing secret is passed through command-line arguments.
class SignRelease {
    public static void main(String[] args) throws Exception {
        Properties p = new Properties();
        try (var input = Files.newInputStream(Path.of("android/signing/keystore.properties"))) {
            p.load(input);
        }
        KeyStore ks = KeyStore.getInstance(Path.of("android").resolve(p.getProperty("storeFile")).toFile(),
                p.getProperty("storePassword").toCharArray());
        String alias = p.getProperty("keyAlias");
        var actual = ks.getCertificate(alias).getPublicKey().getEncoded();
        var expected = Base64.getDecoder().decode(Files.readString(Path.of("server/release-key.txt")).trim());
        if (!Arrays.equals(actual, expected)) throw new SecurityException("Release key does not match the pinned key");
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign((PrivateKey)ks.getKey(alias, p.getProperty("keyPassword").toCharArray()));
        signer.update(Files.readAllBytes(Path.of(args[0])));
        System.out.print(Base64.getEncoder().encodeToString(signer.sign()));
    }
}
