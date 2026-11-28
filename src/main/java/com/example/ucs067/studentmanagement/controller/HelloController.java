package com.example.ucs067.studentmanagement.controller;

import java.util.List;

import com.example.ucs067.studentmanagement.Course;
import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.repository.CourseRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Preserved Enterprise Java Lab Experiments 1-9 Controller.
 * Provides backward-compatible endpoints alongside CampusFlow /api/v1 APIs.
 */
@RestController
public class HelloController {

    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;

    public HelloController(
            StudentRepository studentRepository,
            CourseRepository courseRepository) {
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
    }

    @GetMapping("/hello")
    public String hello() {
        return "Hello, Spring Boot!";
    }

    @GetMapping("/student")
    public Student getStudent() {
        return new Student("Rahul", "rahul@example.com");
    }

    // GET all students
    @GetMapping("/students")
    @Transactional(readOnly = true)
    public List<Student> getStudents() {
        return hydrateCourses(studentRepository.findAll());
    }

    // POST - add a new student
    @PostMapping("/students")
    @Transactional
    public Student addStudent(@Valid @RequestBody Student student) {
        Student saved = studentRepository.save(student);
        saved.getCourses().size();
        return saved;
    }

    @GetMapping("/courses")
    @Transactional(readOnly = true)
    public List<Course> getCourses() {
        return courseRepository.findAll();
    }

    @PostMapping("/students/{studentId}/courses")
    @Transactional
    public ResponseEntity<Course> addCourseToStudent(
            @PathVariable int studentId,
            @RequestBody Course course) {

        return studentRepository.findById(studentId)
                .map(student -> {
                    course.setStudent(student);
                    Course savedCourse = courseRepository.save(course);
                    return ResponseEntity.ok(savedCourse);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // GET student by ID
    @GetMapping("/students/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<Student> getStudentById(@PathVariable int id) {
        return studentRepository.findById(id)
                .map(s -> {
                    s.getCourses().size();
                    return ResponseEntity.ok(s);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // GET students sorted by name
    @GetMapping("/students/sort/name")
    @Transactional(readOnly = true)
    public List<Student> getStudentsSortedByName() {
        return hydrateCourses(studentRepository.findAll(Sort.by("name")));
    }

    @GetMapping("/students/page")
    @Transactional(readOnly = true)
    public Page<Student> getStudentsPage(Pageable pageable) {
        Page<Student> page = studentRepository.findAll(pageable);
        hydrateCourses(page.getContent());
        return page;
    }

    @GetMapping("/students/search/name/{name}")
    @Transactional(readOnly = true)
    public List<Student> searchByName(@PathVariable String name) {
        return hydrateCourses(studentRepository.findByName(name));
    }

    @GetMapping("/students/search/name/contains/{keyword}")
    @Transactional(readOnly = true)
    public List<Student> searchByNameContaining(@PathVariable String keyword) {
        return hydrateCourses(studentRepository.findByNameContaining(keyword));
    }

    @GetMapping("/students/search/email/{email}")
    @Transactional(readOnly = true)
    public List<Student> searchByEmail(@PathVariable String email) {
        return hydrateCourses(studentRepository.findByEmail(email));
    }

    // PUT - update an existing student
    @PutMapping("/students/{id}")
    @Transactional
    public ResponseEntity<Student> updateStudent(
            @PathVariable int id,
            @Valid @RequestBody Student updatedStudent) {

        return studentRepository.findById(id)
                .map(student -> {
                    student.setName(updatedStudent.getName());
                    student.setEmail(updatedStudent.getEmail());
                    Student savedStudent = studentRepository.save(student);
                    savedStudent.getCourses().size();
                    return ResponseEntity.ok(savedStudent);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE - delete a student
    @DeleteMapping("/students/{id}")
    @Transactional
    public ResponseEntity<String> deleteStudent(@PathVariable int id) {
        if (!studentRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        studentRepository.deleteById(id);
        return ResponseEntity.ok("Student deleted successfully");
    }

    private List<Student> hydrateCourses(List<Student> students) {
        students.forEach(s -> s.getCourses().size());
        return students;
    }
}
