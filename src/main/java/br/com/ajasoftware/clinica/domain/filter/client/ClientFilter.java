package br.com.ajasoftware.clinica.domain.filter.client;

import br.com.ajasoftware.clinica.domain.filter.FilterBase;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClientFilter extends FilterBase {
    private String cpf;
    private Boolean status;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthDateStart;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthDateEnd;

    public Integer getBirthDateStartMonthDay() {
        return birthDateStart != null ? birthDateStart.getMonthValue() * 100 + birthDateStart.getDayOfMonth() : null;
    }

    public Integer getBirthDateEndMonthDay() {
        return birthDateEnd != null ? birthDateEnd.getMonthValue() * 100 + birthDateEnd.getDayOfMonth() : null;
    }
}