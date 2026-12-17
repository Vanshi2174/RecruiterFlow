package com.recruitflow;

import com.recruitflow.entity.Candidate;
import com.recruitflow.entity.JobPost;
import com.recruitflow.service.StrictFilterService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class StrictFilterServiceTest {

    @Autowired
    private StrictFilterService filterService;

    @Test
    void rejectsNonUsAndBenchAndDomainMismatch_acceptsUsJavaC2C() {
        Candidate javaCandidate = new Candidate();
        javaCandidate.setPrimaryRole("Java Developer");
        javaCandidate.setTargetRolesJson("[\"Java Developer\", \"Spring Boot Engineer\"]");
        javaCandidate.setExclusionKeywordsJson("[\"hotlist\", \"available consultants\"]");

        var indiaPost = filterService.evaluatePost(
                "Java Developer",
                "Hiring Java Developer in Pune, India for immediate joiners.",
                javaCandidate
        );
        assertThat(indiaPost.status()).isEqualTo(JobPost.Status.REJECTED);
        assertThat(indiaPost.rejectionReason()).containsIgnoringCase("non-US");

        var benchPost = filterService.evaluatePost(
                "Java Consultant",
                "Hi Connections, I have Java developers on my bench available for C2C roles.",
                javaCandidate
        );
        assertThat(benchPost.status()).isEqualTo(JobPost.Status.REJECTED);
        assertThat(benchPost.rejectionReason()).containsIgnoringCase("bench");

        var qaPost = filterService.evaluatePost(
                "Senior QA Automation SDET",
                "Hiring SDET Selenium Cypress engineer in Chicago, IL.",
                javaCandidate
        );
        assertThat(qaPost.status()).isEqualTo(JobPost.Status.REJECTED);
        assertThat(qaPost.rejectionReason()).containsIgnoringCase("mismatch");

        var validUsPost = filterService.evaluatePost(
                "Senior Java Spring Boot Developer (C2C)",
                "Direct client in Dallas, TX hiring Java 17, Spring Boot, Kafka, AWS developer.",
                javaCandidate
        );
        assertThat(validUsPost.status()).isEqualTo(JobPost.Status.RELEVANT);
        assertThat(validUsPost.detectedLocation()).isEqualToIgnoringCase("Dallas");
    }

    @Test
    void selectsTopThreeVerifiedCandidateSkills() {
        List<String> actualSkills = List.of("Java 17", "Spring Boot", "PostgreSQL", "Kafka", "Docker");
        String jd = "Need a Java engineer strong in Kafka, PostgreSQL, Docker, and Kubernetes.";
        List<String> top3 = filterService.selectTopThreeCandidateSkills(jd, actualSkills);
        assertThat(top3).containsExactly("PostgreSQL", "Kafka", "Docker");
    }
}
