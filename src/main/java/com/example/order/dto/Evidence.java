package com.example.order.dto;

public class Evidence {
    private String id;
    private String type;
    private String snippet;
    private String sourceLink;
    private double similarityScore;

    public Evidence(){}

    public Evidence(String id, String type, String snippet, String sourceLink, double similarityScore){
        this.id=id;this.type=type;this.snippet=snippet;this.sourceLink=sourceLink;this.similarityScore=similarityScore;
    }
    // getters/setters
    public String getId(){return id;} public void setId(String v){id=v;}
    public String getType(){return type;} public void setType(String v){type=v;}
    public String getSnippet(){return snippet;} public void setSnippet(String v){snippet=v;}
    public String getSourceLink(){return sourceLink;} public void setSourceLink(String v){sourceLink=v;}
    public double getSimilarityScore(){return similarityScore;} public void setSimilarityScore(double v){similarityScore=v;}
}
