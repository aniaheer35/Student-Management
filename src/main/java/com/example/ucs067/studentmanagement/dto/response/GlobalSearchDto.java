package com.example.ucs067.studentmanagement.dto.response;

import java.util.List;

public record GlobalSearchDto(
        List<SearchItem> students,
        List<SearchItem> faculty,
        List<SearchItem> departments,
        List<SearchItem> courses,
        List<SearchItem> announcements
) {
    public record SearchItem(
            Integer id,
            String title,
            String subtitle,
            String route
    ) {
    }
}
