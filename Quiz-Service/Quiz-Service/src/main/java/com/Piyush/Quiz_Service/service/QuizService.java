package com.Piyush.Quiz_Service.service;
import com.Piyush.Quiz_Service.Feign.QuizInterface;
import com.Piyush.Quiz_Service.dao.QuizDao;
import com.Piyush.Quiz_Service.model.Question;
import com.Piyush.Quiz_Service.model.QuestionWrapper;
import com.Piyush.Quiz_Service.model.Quiz;
import com.Piyush.Quiz_Service.model.Response;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.repository.QueryRewriter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class QuizService {
    @Autowired
    QuizDao quizDao;

    @Autowired
    QuizInterface quizInterface;
//    @Autowired
//    QuestionDao questionDao;

    public ResponseEntity<String> createQuiz(String category, int numQ, String title) {

   List<Integer> questions = quizInterface.getQuestionsForQuiz(category,numQ).getBody();
       Quiz quiz = new Quiz();
       quiz.setTitle(title);
       quiz.setQuestionsIds(questions);
        quizDao.save(quiz);
       return new ResponseEntity<>("Succes", HttpStatus.CREATED);
    }

    public ResponseEntity<List<QuestionWrapper>> getQuizQuestions(Integer id) {
        Quiz quiz = quizDao.findById(id).get();
        List<Integer> questionIds = quiz.getQuestionsIds();
        ResponseEntity<List<QuestionWrapper>> questions = quizInterface.getQuestionsFromId(questionIds);
        return questions;
    }

    public ResponseEntity<Integer> calculateResult(Integer id, List<Response> responses) {
      ResponseEntity<Integer> score = quizInterface.getScore(responses);
      return score;
    }
}
