package br.com.ajasoftware.clinica.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NumericToWordsPtBrTest {

    @Test
    @DisplayName("Should convert various numeric values to Portuguese words in full successfully")
    void shouldConvertValuesToWordsSuccessfully() {
        assertEquals("Mil quinhentos e vinte reais e quarenta e cinco centavos", 
                NumericToWordsPtBr.convertToWords(new BigDecimal("1520.45")));
        
        assertEquals("Um real", 
                NumericToWordsPtBr.convertToWords(new BigDecimal("1.00")));
        
        assertEquals("Um real e um centavo", 
                NumericToWordsPtBr.convertToWords(new BigDecimal("1.01")));
                
        assertEquals("Dois reais", 
                NumericToWordsPtBr.convertToWords(new BigDecimal("2.00")));

        assertEquals("Cinco centavos", 
                NumericToWordsPtBr.convertToWords(new BigDecimal("0.05")));

        assertEquals("Cento e vinte e cinco mil reais", 
                NumericToWordsPtBr.convertToWords(new BigDecimal("125000.00")));

        assertEquals("Um milhão de reais", 
                NumericToWordsPtBr.convertToWords(new BigDecimal("1000000.00")));

        assertEquals("Zero reais", 
                NumericToWordsPtBr.convertToWords(BigDecimal.ZERO));

        assertEquals("Cem reais", 
                NumericToWordsPtBr.convertToWords(new BigDecimal("100.00")));

        assertEquals("Cento e um reais", 
                NumericToWordsPtBr.convertToWords(new BigDecimal("101.00")));
    }
}
