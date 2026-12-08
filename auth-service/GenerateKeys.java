import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.KeyPairGenerator;
import java.util.Base64;

class GenerateKeys {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createDirectories(Path.of("keys"));
        Path privateKey = directory.resolve("private.pem");
        Path publicKey = directory.resolve("public.pem");
        if (Files.exists(privateKey) || Files.exists(publicKey)) {
            throw new IllegalStateException("Un fichier de clé existe déjà dans keys/.");
        }

        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        writePem(privateKey, "PRIVATE KEY", pair.getPrivate().getEncoded());
        writePem(publicKey, "PUBLIC KEY", pair.getPublic().getEncoded());
        System.out.println("Paire RSA créée dans keys/.");
    }

    private static void writePem(Path file, String type, byte[] bytes) throws Exception {
        String body = Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(bytes);
        String pem = "-----BEGIN " + type + "-----\n" + body + "\n-----END " + type + "-----\n";
        Files.writeString(file, pem, StandardOpenOption.CREATE_NEW);
    }
}
