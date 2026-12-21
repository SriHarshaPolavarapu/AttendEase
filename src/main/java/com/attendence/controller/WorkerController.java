
package com.attendence.controller;

import com.attendence.entity.Worker;
import com.attendence.service.WorkerService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workers")
@CrossOrigin(origins = "http://localhost:5173")
public class WorkerController {

    private final WorkerService workerService;

    public WorkerController(WorkerService workerService) {
        this.workerService = workerService;
    }

    private Map<String, Object> toResponse(Worker worker) {
        return Map.of(
            "id", worker.getId(),
            "contractorId", worker.getContractor().getId(),
            "workerCode", worker.getWorkerCode(),
            "fullName", worker.getFullName(),
            "skillLevel", worker.getSkillLevel(),
            "active", worker.getActive(),
            "createdAt", worker.getCreatedAt()
        );
    }

    @PostMapping
    public Map<String, Object> createWorker(@RequestBody Worker worker) {
        return toResponse(workerService.createWorker(worker));
    }

    @GetMapping
    public List<Map<String, Object>> getAllWorkers() {
        return workerService.getAllWorkers()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public Map<String, Object> getWorkerById(@PathVariable Long id) {
        return toResponse(workerService.getWorkerById(id));
    }

    @GetMapping("/contractor/{contractorId}")
    public List<Map<String, Object>> getWorkersByContractor(
            @PathVariable Long contractorId) {
        return workerService.getWorkersByContractor(contractorId)
                .stream()
                .map(this::toResponse)
                .toList();
    }
}
