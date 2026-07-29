package br.com.ajasoftware.clinica.utils;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

/**
 * Utility to convert numeric values to Brazilian Portuguese written form (por extenso).
 */
public class NumericToWordsPtBr {

    private static final String[] UNIDADES = {
        "", "um", "dois", "três", "quatro", "cinco", "seis", "sete", "oito", "nove"
    };

    private static final String[] DEZ_A_DEZENOVE = {
        "dez", "onze", "doze", "treze", "quatorze", "quinze", "dezesseis", "dezessete", "dezoito", "dezenove"
    };

    private static final String[] DEZENAS = {
        "", "dez", "vinte", "trinta", "quarenta", "cinquenta", "sessenta", "setenta", "oitenta", "noventa"
    };

    private static final String[] CENTENAS = {
        "", "cento", "duzentos", "trezentos", "quatrocentos", "quinhentos", "seiscentos", "setecentos", "oitocentos", "novecentos"
    };

    private static final String[][] GRUPOS = {
        {"", ""},
        {"mil", "mil"},
        {"milhão", "milhões"},
        {"bilhão", "bilhões"},
        {"trilhão", "trilhões"}
    };

    /**
     * Converts a BigDecimal amount to its written-out Portuguese currency form.
     * Example: 1520.45 -> "Mil quinhentos e vinte reais e quarenta e cinco centavos"
     */
    public static String convertToWords(BigDecimal amount) {
        if (amount == null) {
            return "";
        }
        
        amount = amount.setScale(2, java.math.RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) == 0) {
            return "Zero reais";
        }

        BigInteger integerPart = amount.toBigInteger();
        int centsPart = amount.remainder(BigDecimal.ONE).multiply(BigDecimal.valueOf(100)).intValue();

        StringBuilder words = new StringBuilder();

        if (integerPart.compareTo(BigInteger.ZERO) > 0) {
            words.append(integerPartToWords(integerPart));
            if (integerPart.compareTo(BigInteger.ONE) == 0) {
                words.append(" real");
            } else {
                if (needsDeReais(integerPart)) {
                    words.append(" de reais");
                } else {
                    words.append(" reais");
                }
            }
        }

        if (centsPart > 0) {
            if (words.length() > 0) {
                words.append(" e ");
            }
            words.append(hundredToWords(centsPart));
            if (centsPart == 1) {
                words.append(" centavo");
            } else {
                words.append(" centavos");
            }
        }

        if (words.length() > 0) {
            return Character.toUpperCase(words.charAt(0)) + words.substring(1);
        }
        return "";
    }

    private static boolean needsDeReais(BigInteger value) {
        if (value.compareTo(BigInteger.valueOf(1000000)) < 0) {
            return false;
        }
        return value.mod(BigInteger.valueOf(1000000)).compareTo(BigInteger.ZERO) == 0;
    }

    private static String integerPartToWords(BigInteger value) {
        if (value.compareTo(BigInteger.ZERO) == 0) {
            return "zero";
        }

        List<Integer> parts = new ArrayList<>();
        BigInteger temp = value;
        while (temp.compareTo(BigInteger.ZERO) > 0) {
            parts.add(temp.mod(BigInteger.valueOf(1000)).intValue());
            temp = temp.divide(BigInteger.valueOf(1000));
        }

        StringBuilder sb = new StringBuilder();
        for (int i = parts.size() - 1; i >= 0; i--) {
            int current = parts.get(i);
            if (current == 0) {
                continue;
            }

            String groupWord = hundredToWords(current);
            if (i == 1 && current == 1) {
                groupWord = "";
            }

            if (sb.length() > 0) {
                if (i == 0 && (current < 100 || current % 100 == 0)) {
                    sb.append(" e ");
                } else {
                    sb.append(" ");
                }
            }

            sb.append(groupWord);
            String label = "";
            if (i > 0) {
                if (!groupWord.isEmpty()) {
                    sb.append(" ");
                }
                label = current == 1 ? GRUPOS[i][0] : GRUPOS[i][1];
                sb.append(label);
            }
        }

        return sb.toString().trim().replaceAll("\\s+", " ");
    }

    private static String hundredToWords(int number) {
        if (number == 100) {
            return "cem";
        }

        StringBuilder sb = new StringBuilder();
        int c = number / 100;
        int d = (number % 100) / 10;
        int u = number % 10;

        if (c > 0) {
            sb.append(CENTENAS[c]);
        }

        if (d > 0 || u > 0) {
            if (sb.length() > 0) {
                sb.append(" e ");
            }

            if (d == 1) {
                sb.append(DEZ_A_DEZENOVE[u]);
            } else {
                if (d > 1) {
                    sb.append(DEZENAS[d]);
                    if (u > 0) {
                        sb.append(" e ").append(UNIDADES[u]);
                    }
                } else {
                    sb.append(UNIDADES[u]);
                }
            }
        }

        return sb.toString();
    }
}
