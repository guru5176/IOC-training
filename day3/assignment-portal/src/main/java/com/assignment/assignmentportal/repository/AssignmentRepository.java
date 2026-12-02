package com.assignment.assignmentportal.repository;

import com.assignment.assignmentportal.model.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
}
