package com.assignment.assignmentportal.service;

import com.assignment.assignmentportal.entity.Student;
import com.assignment.assignmentportal.exception.DuplicateStudentException;
import com.assignment.assignmentportal.exception.StudentNotFoundException;
import com.assignment.assignmentportal.repository.StudentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public Student createStudent(Student student) {
        normalizeFields(student);
        checkForDuplicateDetails(student, null);
        student.setId(null);
        return saveStudent(student);
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    public Student getStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException(id));
    }

    public Student updateStudent(Long id, Student updatedStudent) {
        getStudentById(id);
        normalizeFields(updatedStudent);
        checkForDuplicateDetails(updatedStudent, id);
        updatedStudent.setId(id);
        return saveStudent(updatedStudent);
    }

    public void deleteStudent(Long id) {
        studentRepository.delete(getStudentById(id));
    }

    private void normalizeFields(Student student) {
        student.setName(student.getName().trim());
        student.setRollNumber(student.getRollNumber().trim());
        student.setEmail(student.getEmail().trim());
        student.setDepartment(student.getDepartment().trim());
    }

    private void checkForDuplicateDetails(Student student, Long currentStudentId) {
        boolean duplicateRollNumber = currentStudentId == null
                ? studentRepository.existsByRollNumberIgnoreCase(student.getRollNumber())
                : studentRepository.existsByRollNumberIgnoreCaseAndIdNot(student.getRollNumber(), currentStudentId);

        if (duplicateRollNumber) {
            throw new DuplicateStudentException("Roll number is already in use");
        }

        boolean duplicateEmail = currentStudentId == null
                ? studentRepository.existsByEmailIgnoreCase(student.getEmail())
                : studentRepository.existsByEmailIgnoreCaseAndIdNot(student.getEmail(), currentStudentId);

        if (duplicateEmail) {
            throw new DuplicateStudentException("Email is already in use");
        }
    }

    private Student saveStudent(Student student) {
        try {
            return studentRepository.saveAndFlush(student);
        } catch (DataIntegrityViolationException exception) {
            // The database unique constraints also protect against simultaneous duplicate requests.
            throw new DuplicateStudentException("Roll number or email is already in use");
        }
    }
}
