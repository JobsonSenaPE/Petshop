public class Tutor {
    private final int id;
    private final String name;
    private final String cpf;
    private final String telefone;

    public Tutor(int id, String name, String cpf, String telefone) {
        this.id = id;
        this.name = name;
        this.cpf = cpf;
        this.telefone = telefone;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCpf() { return cpf; }
    public String getTelefone() { return telefone; }

    @Override
    public String toString() {
        return "Tutor{id=" + id + ", name='" + name + "', cpf='" + cpf + "', phone='" + telefone + "'}";
    }
}
