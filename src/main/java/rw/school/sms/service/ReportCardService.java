
package rw.school.sms.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import rw.school.sms.entity.*;
import rw.school.sms.repository.*;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportCardService {

    private final StudentRepository studentRepository;
    private final TermRepository termRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final GradeRepository gradeRepository;

    public Map<String, Object> build(Integer studentId, Integer termId) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        Term term = termRepository.findById(termId)
                .orElseThrow(() -> new IllegalArgumentException("Term not found"));
        Enrollment enrollment = enrollmentRepository
                .findByStudentIdAndAcademicYearId(studentId, term.getAcademicYear().getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Student is not enrolled in a class for this term's academic year"));
        SchoolClass schoolClass = enrollment.getSchoolClass();

        // all marks of the whole class for this term (needed for the position)
        List<Grade> classGrades = gradeRepository
                .findByAssessment_ClassSubject_SchoolClass_IdAndAssessment_Term_Id(schoolClass.getId(), termId);

        Map<Integer, List<Grade>> byStudent = classGrades.stream()
                .collect(Collectors.groupingBy(g -> g.getStudent().getId()));

        Map<Integer, Double> overall = new HashMap<>();
        for (Map.Entry<Integer, List<Grade>> e : byStudent.entrySet()) {
            overall.put(e.getKey(), average(subjectPercents(e.getValue())));
        }

        // this student's subjects
        List<Grade> myGrades = byStudent.getOrDefault(studentId, List.of());
        Map<Integer, Double> myPercents = subjectPercents(myGrades);
        Map<Integer, List<Grade>> mySubjects = myGrades.stream()
                .collect(Collectors.groupingBy(
                        g -> g.getAssessment().getClassSubject().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<Map<String, Object>> subjects = new ArrayList<>();
        for (Map.Entry<Integer, List<Grade>> e : mySubjects.entrySet()) {

            List<Map<String, Object>> items = new ArrayList<>();
            for (Grade g : e.getValue()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("title", g.getAssessment().getTitle());
                item.put("type", g.getAssessment().getType());
                item.put("score", g.getScore());
                item.put("maxScore", g.getAssessment().getMaxScore());
                item.put("weight", g.getAssessment().getWeight());
                items.add(item);
            }

            double pct = myPercents.get(e.getKey());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("subject", e.getValue().get(0).getAssessment().getClassSubject().getSubject().getName());
            row.put("percent", round1(pct));
            row.put("grade", letter(pct));
            row.put("assessments", items);
            subjects.add(row);
        }

        Double myOverall = overall.get(studentId);
        Integer position = null;
        if (myOverall != null) {
            long better = overall.values().stream().filter(v -> v > myOverall).count();
            position = (int) better + 1;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("studentId", student.getId());
        body.put("admissionNo", student.getAdmissionNo());
        body.put("studentName", student.getFirstName() + " " + student.getLastName());
        body.put("class", schoolClass.getName());
        body.put("term", term.getName());
        body.put("academicYear", term.getAcademicYear().getName());
        body.put("subjects", subjects);
        body.put("averagePercent", myOverall == null ? null : round1(myOverall));
        body.put("overallGrade", myOverall == null ? null : letter(myOverall));
        body.put("position", position);
        body.put("outOf", overall.size());
        return body;
    }

    // subject id -> weighted percentage
    private Map<Integer, Double> subjectPercents(List<Grade> grades) {
        Map<Integer, List<Grade>> bySubject = grades.stream()
                .collect(Collectors.groupingBy(g -> g.getAssessment().getClassSubject().getId()));

        Map<Integer, Double> result = new LinkedHashMap<>();
        for (Map.Entry<Integer, List<Grade>> e : bySubject.entrySet()) {
            double weighted = 0;
            double weights = 0;
            for (Grade g : e.getValue()) {
                double percent = g.getScore().doubleValue() / g.getAssessment().getMaxScore().doubleValue() * 100;
                double w = g.getAssessment().getWeight().doubleValue();
                weighted += percent * w;
                weights += w;
            }
            result.put(e.getKey(), weights == 0 ? 0 : weighted / weights);
        }
        return result;
    }

    private double average(Map<Integer, Double> percents) {
        return percents.values().stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    private double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    // change these limits to match your school's grading scale
    private String letter(double pct) {
        if (pct >= 80) return "A";
        if (pct >= 70) return "B";
        if (pct >= 60) return "C";
        if (pct >= 50) return "D";
        if (pct >= 40) return "E";
        return "F";
    }
}