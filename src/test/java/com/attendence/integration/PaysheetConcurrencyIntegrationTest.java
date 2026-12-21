
package com.attendence.integration;

import com.attendence.AttendenceSystemApplication;
import com.attendence.entity.AttendanceDay;
import com.attendence.entity.Contractor;
import com.attendence.entity.Paysheet;
import com.attendence.entity.PaysheetItem;
import com.attendence.entity.Worker;

import com.attendence.repository.AttendanceDayRepository;
import com.attendence.repository.ContractorRepository;
import com.attendence.repository.PaysheetItemRepository;
import com.attendence.repository.PaysheetRepository;
import com.attendence.repository.WorkerRepository;

import com.attendence.service.PaysheetService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = AttendenceSystemApplication.class)
@ActiveProfiles("test")
class PaysheetConcurrencyIntegrationTest {

    @Autowired
    private PaysheetService paysheetService;

    @Autowired
    private ContractorRepository contractorRepository;

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private AttendanceDayRepository attendanceDayRepository;

    @Autowired
    private PaysheetRepository paysheetRepository;

    @Autowired
    private PaysheetItemRepository paysheetItemRepository;

    @Test
    void onlyOneConcurrentApprovalShouldSucceed() throws Exception {

        // 1. Create a unique test contractor.
        String uniqueId = UUID.randomUUID().toString();

        Contractor contractor = new Contractor();
        contractor.setName("Concurrency Test " + uniqueId);
        contractor.setContactNumber("9999999999");

        contractor = contractorRepository.saveAndFlush(contractor);

        // 2. Create a test worker.
        Worker worker = new Worker();
        worker.setContractor(contractor);
        worker.setWorkerCode("CONC-" + uniqueId);
        worker.setFullName("Concurrency Test Worker");
        worker.setSkillLevel("SKILLED");

        worker = workerRepository.saveAndFlush(worker);

        // 3. Create an attendance record.
        AttendanceDay attendance = new AttendanceDay();
        attendance.setWorker(worker);
        attendance.setAttendanceDate(LocalDate.now());
        attendance.setStatus("FULL_DAY");
        attendance.setLate(false);
        attendance.setPayableMinutes(480);
        attendance.setOvertimeMinutes(0);
        attendance.setDailyRate(new BigDecimal("800.00"));
        attendance.setBaseAmount(new BigDecimal("800.00"));
        attendance.setOvertimeAmount(BigDecimal.ZERO);
        attendance.setTotalAmount(new BigDecimal("800.00"));
        attendance.setFinalized(false);

        attendance = attendanceDayRepository.saveAndFlush(attendance);

        // 4. Create a Draft paysheet.
        Paysheet paysheet = new Paysheet();
        paysheet.setContractor(contractor);
        paysheet.setAttendanceDate(LocalDate.now());
        paysheet.setStatus("DRAFT");
        paysheet.setTotalAmount(new BigDecimal("800.00"));

        paysheet = paysheetRepository.saveAndFlush(paysheet);

        Long paysheetId = paysheet.getId();
        Long attendanceId = attendance.getId();

        // 5. Add the paysheet item.
        PaysheetItem item = new PaysheetItem();
        item.setPaysheet(paysheet);
        item.setAttendanceDay(attendance);
        item.setWorkerNameSnapshot(worker.getFullName());
        item.setDailyRateSnapshot(new BigDecimal("800.00"));
        item.setBaseAmount(new BigDecimal("800.00"));
        item.setOvertimeAmount(BigDecimal.ZERO);
        item.setAdjustmentAmount(BigDecimal.ZERO);
        item.setTotalAmount(new BigDecimal("800.00"));

        paysheetItemRepository.saveAndFlush(item);

        // 6. Prepare two simultaneous approval requests.
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {

            Future<Boolean> firstRequest = executor.submit(() -> {

                ready.countDown();
                start.await();

                try {
                    paysheetService.approvePaysheet(
                            paysheetId, "Admin-1");
                    return true;
                } catch (IllegalStateException exception) {
                    return false;
                }
            });

            Future<Boolean> secondRequest = executor.submit(() -> {

                ready.countDown();
                start.await();

                try {
                    paysheetService.approvePaysheet(
                            paysheetId, "Admin-2");
                    return true;
                } catch (IllegalStateException exception) {
                    return false;
                }
            });

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both requests should be ready"
            );

            // Release both requests together.
            start.countDown();

            boolean firstSucceeded =
                    firstRequest.get(30, TimeUnit.SECONDS);

            boolean secondSucceeded =
                    secondRequest.get(30, TimeUnit.SECONDS);

            int successfulApprovals =
                    (firstSucceeded ? 1 : 0)
                            + (secondSucceeded ? 1 : 0);

            // Exactly one approval must succeed.
            assertEquals(
                    1,
                    successfulApprovals,
                    "Exactly one concurrent approval must succeed"
            );

        } finally {
            executor.shutdownNow();
        }

        // 7. Verify the final database state.
        Paysheet finalPaysheet =
                paysheetRepository.findById(paysheetId)
                        .orElseThrow();

        AttendanceDay finalAttendance =
                attendanceDayRepository.findById(attendanceId)
                        .orElseThrow();

        assertEquals("APPROVED", finalPaysheet.getStatus());
        assertNotNull(finalPaysheet.getApprovedAt());
        assertTrue(finalAttendance.getFinalized());
    }
}
