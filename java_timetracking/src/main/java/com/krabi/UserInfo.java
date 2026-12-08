package com.krabi;

import java.util.List;

public record UserInfo(String sub, String email, String username, List<String> groups) {
}
