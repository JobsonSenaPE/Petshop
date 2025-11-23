public class Pet implements Animal {
    private final int id;
    private final String nome;
    private final Especie especie;
    private final double peso;
    private final int idade;
    private final Tutor tutor;

    public Pet(int id, String name, Especie specie,double peso, int idade, Tutor tutor) {
        this.id = id;
        this.nome = name;
        this.especie = specie;
        this.peso = peso;
        this.idade = idade;
        this.tutor = tutor;
    }

    public int getId() { return id; }

    public String getName() { return nome; }

    public Especie getEspecie() { return especie; }


    public double getWeight() { return peso; }
    public int getAge() { return idade; }
    public Tutor getTutor() { return tutor; }

    public String makeSound() {
        if (especie == Especie.Cao) return "Au au!";
        else if (especie == Especie.Gato) return "Miau!";
        else return "Piu!";
    }

    @Override
    public String toString() {
        return "Pet{id=" + id + ", name='" + nome + "', species=" + especie +
                ", peso=" + peso + ", age=" + idade +
                ", tutor=" + tutor.getName() + "}";
    }
}
