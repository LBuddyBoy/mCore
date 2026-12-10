package dev.minechase.core.api.season.model;

import lombok.Getter;

@Getter
public class SeasonStatistic {

    private final String name;
    private final double value;

    public SeasonStatistic(String name, double value) {
        this.name = name;
        this.value = value;
    }



}
