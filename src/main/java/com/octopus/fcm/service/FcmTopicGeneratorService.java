package com.octopus.fcm.service;

import java.util.List;
import java.util.Map;

public interface FcmTopicGeneratorService {
    
    List<String> generateTopics(String username, Map<String, String> userAttributes);
    
    List<String> generateAdminTopics(Integer adminRoleId);
    
    List<String> generateAttributeTopics(Map<String, String> userAttributes);
    
    String encodeTopicValue(String value);
}
