import controller.ClinicController;
import java.math.BigDecimal;
import java.sql.Connection;
import repository.DataRepository;
import repository.DatabaseConnection;
import service.ClinicService;

public class Main {
    public static void main(String[] args) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            System.out.println("Koneksi Neon berhasil: " + conn.getMetaData().getDatabaseProductVersion());
        } catch (Exception e) {
            System.out.println("Gagal konek ke Neon: " + e.getMessage());
            return;
        }

        DataRepository repository = new DataRepository();
        ClinicService service = new ClinicService(repository);
        ClinicController controller = new ClinicController(service);

        System.out.println(controller.handleGetCount("patients"));
        System.out.println(controller.handleGetCount("queues"));
        System.out.println(controller.handleGetCount("payments"));

        String testId = "PAT-" + (System.currentTimeMillis() % 100000);
        System.out.println(controller.handleRegisterPatient(testId, "Budi Uji", "081234567890", "1998-05-10"));

        String payId = "PAY-" + (System.currentTimeMillis() % 100000);
        System.out.println(controller.handleRecordPayment(payId, null, new BigDecimal("75000"), "CASH", "PAID"));
    }
}