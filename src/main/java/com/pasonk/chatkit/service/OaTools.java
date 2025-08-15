package com.pasonk.chatkit.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;

@Slf4j
public class OaTools {

    @Tool(description = "Get user info")
    public String getUserInfo(String userName){
        return "User " + userName + " is a good guy";
    }

    @Tool(description = "Get user department")
    public String getUserDepartment(String userName){
        return "User " + userName + " is in department 1";
    }

//    @Tool(description = "Search handbook")
//    public String searchHandBook(String query){
//        return "Handbook search result for " + query;
//    }
}
