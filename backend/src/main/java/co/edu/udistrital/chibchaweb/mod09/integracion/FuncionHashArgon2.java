package co.edu.udistrital.chibchaweb.mod09.integracion;

import co.edu.udistrital.chibchaweb.mod09.dominio.FuncionHash;

import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class FuncionHashArgon2 implements FuncionHash {

    private static final int BYTES_SAL = 16;
    private static final int BYTES_HASH = 32;
    private static final int PARALELISMO = 1;

    private final Integer iteraciones;
    private final Integer memoriaKb;
    private final SecureRandom aleatorio = new SecureRandom();

    public FuncionHashArgon2(@Value("${chibchaweb.argon2.iteraciones:3}") Integer iteraciones,
                             @Value("${chibchaweb.argon2.memoria-kb:65536}") Integer memoriaKb) {
        this.iteraciones = iteraciones;
        this.memoriaKb = memoriaKb;
    }

    @Override
    public String generarSal() {
        byte[] bytes = new byte[BYTES_SAL];
        aleatorio.nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Override
    public String calcular(String contrasenia, String sal) {
        Argon2Parameters parametros = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withSalt(Base64.getDecoder().decode(sal))
                .withIterations(iteraciones)
                .withMemoryAsKB(memoriaKb)
                .withParallelism(PARALELISMO)
                .build();
        Argon2BytesGenerator generador = new Argon2BytesGenerator();
        generador.init(parametros);
        byte[] hash = new byte[BYTES_HASH];
        generador.generateBytes(contrasenia.getBytes(StandardCharsets.UTF_8), hash);
        return Base64.getEncoder().encodeToString(hash);
    }
}
