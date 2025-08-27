package com.census.model;

import java.util.Date;

public class Person {
    private Long personId;
    private Integer personLineNumber;
    private String fullName;
    private String relationshipToHead;
    private String sex;
    private Date dateOfBirth;
    private Integer age;
    private String nationality;
    private String birthplaceRegion;
    private String religion;
    private String educationLevel;
    private String employmentStatus;
    private String occupation;
    private Long householdId;

    public Person() {}

    public Person(String fullName, String relationshipToHead, String sex,
                  Integer age, Long householdId) {
        this.fullName = fullName;
        this.relationshipToHead = relationshipToHead;
        this.sex = sex;
        this.age = age;
        this.householdId = householdId;
        this.nationality = "Ghanaian by birth";
    }

    // Getters and Setters
    public Long getPersonId() { return personId; }
    public void setPersonId(Long personId) { this.personId = personId; }

    public Integer getPersonLineNumber() { return personLineNumber; }
    public void setPersonLineNumber(Integer personLineNumber) {
        this.personLineNumber = personLineNumber;
    }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getRelationshipToHead() { return relationshipToHead; }
    public void setRelationshipToHead(String relationshipToHead) {
        this.relationshipToHead = relationshipToHead;
    }

    public String getSex() { return sex; }
    public void setSex(String sex) { this.sex = sex; }

    public Date getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(Date dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }

    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }

    public String getBirthplaceRegion() { return birthplaceRegion; }
    public void setBirthplaceRegion(String birthplaceRegion) {
        this.birthplaceRegion = birthplaceRegion;
    }

    public String getReligion() { return religion; }
    public void setReligion(String religion) { this.religion = religion; }

    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) {
        this.educationLevel = educationLevel;
    }

    public String getEmploymentStatus() { return employmentStatus; }
    public void setEmploymentStatus(String employmentStatus) {
        this.employmentStatus = employmentStatus;
    }

    public String getOccupation() { return occupation; }
    public void setOccupation(String occupation) { this.occupation = occupation; }

    public Long getHouseholdId() { return householdId; }
    public void setHouseholdId(Long householdId) { this.householdId = householdId; }
}