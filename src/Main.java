import controller.ClinicController;
import java.math.BigDecimal;
import repository.DataRepository;
import service.ClinicService;

public class Main {
    public static void main(String[] args) {
        DataRepository repository = new DataRepository();
        ClinicService service = new ClinicService(repository);
        ClinicController controller = new ClinicController(service);

        String docId = "DOC-" + (System.currentTimeMillis() % 100000);
        System.out.println(controller.handleAddDoctor(docId, "dr. Sari", "Umum", true));

        String patId = "PAT-" + (System.currentTimeMillis() % 100000);
        System.out.println(controller.handleRegisterPatient(patId, "Rina Uji", "081298765432", "1999-08-17"));

        String aptId = "APT-" + (System.currentTimeMillis() % 100000);
        System.out.println(controller.handleCreateAppointment(aptId, patId, docId, "2026-12-07 09:00"));

        String payId = "PAY-" + (System.currentTimeMillis() % 100000);
        System.out.println(controller.handleRecordPayment(payId, aptId, new BigDecimal("100000"), "QRIS", "PENDING"));
        System.out.println(controller.handleUpdatePaymentStatus(payId, "PAID"));

        System.out.println("--- Daftar Pembayaran ---");
        controller.handleGetPayments().forEach(System.out::println);
    }
}