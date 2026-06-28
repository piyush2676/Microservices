package com.Piyush.QuizAppMicro.dao;

import com.Piyush.QuizAppMicro.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizDao extends JpaRepository<Quiz,Integer> {
}
