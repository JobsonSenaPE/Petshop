
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PetManager {
    private final List<Tutor> tutors = new ArrayList<>();
    private final List<Pet> pets = new ArrayList<>();
    private final List<ServiceRecord> records = new ArrayList<>();

    private int tutorIdCounter = 1;
    private int petIdCounter = 1;
    private int recordIdCounter = 1;

    // Cadastrar tutor
    public Tutor addTutor(String name, String cpf, String telefone) {
        Tutor t = new Tutor(tutorIdCounter++, name, cpf, telefone);
        tutors.add(t);
        return t;
    }

    // Encontrar tutor por CPF
    public Optional<Tutor> findTutorByCpf(String cpf) {
        return tutors.stream().filter(t -> t.getCpf().equals(cpf)).findFirst();
    }

    // Cadastrar pet
    public Pet addPet(String name, Especie especie, String s, double peso, int idade, Tutor tutor) {
        Pet p = new Pet(petIdCounter++, name, especie, peso, idade, tutor);
        pets.add(p);
        return p;
    }

    // Encontrar pet por id
    public Optional<Pet> findPetById(int id) {
        return pets.stream().filter(p -> p.getId() == id).findFirst();
    }

    // Listar serviços disponíveis
    public List<Servicos> listAvailableServices() {
        List<Servicos> list = new ArrayList<>();
        for (Servicos s : Servicos.values()) list.add(s);
        return list;
    }

    // Registrar serviço realizado
    public ServiceRecord performService(int petId, Servicos servico) {
        LocalDateTime now = LocalDateTime.now();
        ServiceRecord rec = new ServiceRecord(recordIdCounter++, petId, servico, now);
        records.add(rec);
        return rec;
    }

    // Histórico de serviços de um pet
    public List<ServiceRecord> getServiceHistoryForPet(int petId) {
        List<ServiceRecord> out = new ArrayList<>();
        for (ServiceRecord r : records) {
            if (r.getPetId() == petId) out.add(r);
        }
        return out;
    }

    // Listas para uso em testes ou UI
    public List<Tutor> getAllTutors() { return new ArrayList<>(tutors); }
    public List<Pet> getAllPets() { return new ArrayList<>(pets); }
    public List<ServiceRecord> getAllServiceRecords() { return new ArrayList<>(records); }

    public void performServicos(int id, Servicos servicos) {
    }
}
