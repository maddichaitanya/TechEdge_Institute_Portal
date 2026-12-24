package com.techedge.portal.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.aspectj.weaver.patterns.TypePatternQuestions;

import javax.swing.text.html.Option;

@Entity
@Table(name = "answers")
public class Answer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private Attempt attempt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private TypePatternQuestions.Question question;

    // null means "unanswered" (the student cleared the choice)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "selected_option_id")
    private Option selectedOption;

    public Long getId() { return id; }
    public Attempt getAttempt() { return attempt; }
    public void setAttempt(Attempt v) { this.attempt = v; }
    public TypePatternQuestions.Question getQuestion() { return question; }
    public void setQuestion(TypePatternQuestions.Question v) { this.question = v; }
    public Option getSelectedOption() { return selectedOption; }
    public void setSelectedOption(Option v) { this.selectedOption = v; }
}