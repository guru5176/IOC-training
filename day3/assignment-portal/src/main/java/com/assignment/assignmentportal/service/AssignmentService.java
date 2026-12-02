package com.assignment.assignmentportal.service;

import com.assignment.assignmentportal.exception.AssignmentNotFoundException;
import com.assignment.assignmentportal.model.Assignment;
import com.assignment.assignmentportal.repository.AssignmentRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;

    public AssignmentService(AssignmentRepository assignmentRepository) {
        this.assignmentRepository = assignmentRepository;
    }

    public Assignment createAssignment(Assignment assignment) {
        validateAssignment(assignment);
        assignment.setId(null);
        assignment.setCreatedAt(null);
        return assignmentRepository.save(assignment);
    }

    public List<Assignment> getAllAssignments() {
        return assignmentRepository.findAll();
    }

    public Assignment getAssignmentById(Long id) {
        return assignmentRepository.findById(id)
                .orElseThrow(() -> new AssignmentNotFoundException(id));
    }

    public Assignment updateAssignment(Long id, Assignment updatedAssignment) {
        validateAssignment(updatedAssignment);
        Assignment existingAssignment = getAssignmentById(id);
        updatedAssignment.setId(id);
        updatedAssignment.setCreatedAt(existingAssignment.getCreatedAt());
        return assignmentRepository.save(updatedAssignment);
    }

    public void deleteAssignment(Long id) {
        Assignment assignment = getAssignmentById(id);
        assignmentRepository.delete(assignment);
    }

    private void validateAssignment(Assignment assignment) {
        if (assignment.getAssignedDate() != null
                && assignment.getDeadline() != null
                && !assignment.getDeadline().isAfter(assignment.getAssignedDate())) {
            throw new IllegalArgumentException("Deadline must be after the assigned date");
        }
    }
}
