package br.com.snacksys.pedido;

import java.text.Normalizer;

/** Nome usado para chamar o cliente (RN28): de 2 a 20 letras, com acentos e espaços. */
public final class NomeCliente {

    private static final int MINIMO_LETRAS = 2;
    private static final int MAXIMO_LETRAS = 20;

    private NomeCliente() {
    }

    public static String validar(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new RegraNegocioException("RN28", "digite seu nome para continuar");
        }
        String limpo = Normalizer.normalize(nome, Normalizer.Form.NFC)
                .strip()
                .replaceAll("\\s+", " ");
        boolean soLetrasEEspacos = limpo.codePoints()
                .allMatch(c -> Character.isLetter(c) || c == ' ');
        long letras = limpo.codePoints().filter(Character::isLetter).count();
        if (!soLetrasEEspacos || letras < MINIMO_LETRAS || letras > MAXIMO_LETRAS) {
            throw new RegraNegocioException("RN28",
                    "use de " + MINIMO_LETRAS + " a " + MAXIMO_LETRAS + " letras");
        }
        return limpo;
    }
}
