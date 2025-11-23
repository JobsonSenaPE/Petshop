public class Main {
    public static void main(String[] args) {
        PetManager manager = new PetManager();

        // Cadastrar tutores
        Tutor t1 = manager.addTutor("Ana Silva", "12345678901", "1199999-0001");
        Tutor t2 = manager.addTutor("Bruno Costa", "98765432100", "1198888-0002");

        // Cadastrar pets
        Pet p1 = manager.addPet("Rex", Especie.Cao, "Vira-lata", 12.5, 4, t1);
        Pet p2 = manager.addPet("Mimi", Especie.Gato, "Siamês", 4.2, 2, t2);

        // Mostrar serviços disponíveis
        System.out.println("Serviços disponíveis:");
        for (Servicos s : manager.listAvailableServices()) {
            System.out.println("- " + s.getDescription());
        }

        // Registrar serviços
        manager.performServicos(p1.getId(), Servicos.BANHO);
        manager.performServicos(p2.getId(), Servicos.TOSA);
        manager.performServicos(p1.getId(), Servicos.COMBO_BANHO_TOSA);

        // Exibir histórico do Rex
        System.out.println("\nHistórico de serviços do " + p1.getName() + ":");
        for (ServiceRecord r : manager.getServiceHistoryForPet(p1.getId())) {
            System.out.println(r);
        }
    }
}
