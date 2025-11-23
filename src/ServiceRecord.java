import java.time.LocalDateTime;

public class ServiceRecord {
    private final int id;
    private final int petId;
    private final Servicos servico;
    private final LocalDateTime dateTime;

    public ServiceRecord(int id, int petId, Servicos servico, LocalDateTime dateTime) {
        this.id = id;
        this.petId = petId;
        this.servico = servico;
        this.dateTime = dateTime;
    }

    public int getId() { return id; }
    public int getPetId() { return petId; }
    public Servicos getServicos() { return servico; }
    public LocalDateTime getDateTime() { return dateTime; }

    @Override
    public String toString() {
        return "ServiceRecord{id=" + id + ", petId=" + petId + ", servico=" + servico.getDescription() +
                ", dateTime=" + dateTime + "}";
    }
}
