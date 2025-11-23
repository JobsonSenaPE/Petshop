import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

public enum Servicos {
    BANHO("Banho", new BigDecimal("45.00")),
    TOSA("Tosa", new BigDecimal("60.00")),
    CONSULTA("Consulta", new BigDecimal("90.00")),
    COMBO_BANHO_TOSA("Combo: Banho + Tosa", new BigDecimal("95.00")),
    COMBO_CONSULTA_BANHO("Combo: Consulta + Banho", new BigDecimal("125.00"));

    private final String label;
    private final BigDecimal preco;

    private Servicos(String label, BigDecimal preco) {
        this.label = label;
        this.preco = preco;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public static Optional<Servicos> fromLabel(String label) {
        if (label == null) return Optional.empty();
        String normalized = label.trim();
        return Arrays.stream(values())
                .filter(s -> s.label.equalsIgnoreCase(normalized))
                .findFirst();
    }

    public static List<String> labels() {
        return Arrays.stream(values())
                .map(Servicos::getLabel)
                .collect(Collectors.toList());
    }

    private String formatPreco() {
        NumberFormat fmt = NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));
        return fmt.format(preco);
    }

    @Override
    public String toString() {
        return String.format("%s - %s", label, formatPreco());
    }

    public String getDescription() {
           return toString();
    }
}
