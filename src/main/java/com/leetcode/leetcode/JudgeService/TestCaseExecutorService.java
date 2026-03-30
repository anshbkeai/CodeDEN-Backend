package com.leetcode.leetcode.JudgeService;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.leetcode.leetcode.Core.Dto.SubmissionDto;
import com.leetcode.leetcode.Core.Pojo.Coder;
import com.leetcode.leetcode.Core.Pojo.Problem;
import com.leetcode.leetcode.Core.Pojo.Submission;
import com.leetcode.leetcode.Core.Pojo.TestCases;
import com.leetcode.leetcode.Core.Repositry.CoderRepositry;
import com.leetcode.leetcode.Core.Repositry.ProblemRepositry;
import com.leetcode.leetcode.Core.Repositry.SubmissionRepositry;
import com.leetcode.leetcode.Core.Repositry.SubmissionRepositry;
import com.leetcode.leetcode.Core.Repositry.TestCasesRepositry;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class TestCaseExecutorService {
  //  private final Repositry.SubmissionRepositry submissionRepositry;


    private  final  CoderRepositry  coderRepositry;
    private  final  TestCasesRepositry testCasesRepositry;
    private  final  ProblemRepositry  problemRepositry;
    private  final CoderExecutorService  coderExecutorService;
    private final SubmissionRepositry submissionRepositry;


    public  TestCaseExecutorService(CoderRepositry  coderRepositry,
                        TestCasesRepositry testCasesRepositry,
                        CoderExecutorService coderExecutorService,
                        ProblemRepositry  problemRepositry,
                        SubmissionRepositry submissionRepositry) {
        this.coderRepositry =  coderRepositry;
        this.testCasesRepositry  =  testCasesRepositry;
        this.submissionRepositry = submissionRepositry;
        this.problemRepositry   = problemRepositry;
        this.coderExecutorService  = coderExecutorService;
        //this.submissionRepositry =  submissionRepositry;
    }

    private  void maptoSubmission(Submission  submission, SubmissionDto submissionDto,String  email ){
        submission.setCode(submissionDto.getCode());
        submission.setLanguage(submissionDto.getLanguage());
        submission.setLocalDate(LocalDate.now());
        submission.setProblem_id(submissionDto.getProblem_id());
        submission.setSubmission_id(UUID.randomUUID().toString());
        submission.setCoder(coderRepositry.findByEmail(email).get());
        //RESULT  TO  be  set  after  th e  excuition 
    }
    public  Map<String,String>  run_code(SubmissionDto  submissionDto, String  email) {
        Map<String,String>  map  =  new  HashMap<>();
        Submission submission   =  new Submission();
        maptoSubmission(submission,submissionDto,email);

       log.info("The cast  submission object "+submission.getProblem_id());

        Problem  problem =  problemRepositry.findById(submissionDto.getProblem_id()).orElseThrow();
        //log.info(problem.toString());
        List<TestCases>  testCases_list  =  testCasesRepositry.findByProblem(problem);

       // log.info(testCases_list.stream().toString());
       StringBuilder  input = new StringBuilder();
       StringBuilder  output = new StringBuilder();
       int cnt = 0;
       
       for(TestCases testCases : testCases_list) {
            String result = Arrays.stream(testCases.getTestcase_input().split(","))
                      .map(String::trim)
                      .collect(java.util.stream.Collectors.joining(" "));

            String result1 = Arrays.stream(testCases.getTestcase_output().split(","))
                      .map(String::trim)
                      .collect(java.util.stream.Collectors.joining(" "));
            input.append(result).append("\n");
            output.append(result1).append("\n");
            cnt++;
       }
       output.deleteCharAt(output.length()-1);
       input.insert(0,""+cnt+"\n");
       log.info(input.toString());

       try {
        String outputDocker = coderExecutorService.runCode(submissionDto.getLanguage(), submissionDto.getCode(), input.toString(), submission.getSubmission_id());
        
        log.info(outputDocker + " \n" + output.toString());
        map.put("outputDocker", outputDocker);
       if((outputDocker.equals(output.toString()))) map.put("Result", "Passed");
       else map.put("Result", "Failed");
    } catch (IOException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
    }



        
        //Save  Submission 
        submissionRepositry.save(submission);
        Coder  coder =  coderRepositry.findByEmail(email).get();
        coder.getSubmission_list().add(submission);
        coderRepositry.save(coder);
        return map;

         
    }
}
