package smartanalytics;

public class Student {
    private String id, name, section;
    private int java, dbms, dsa, maths, english;

    public Student(String id, String name, String section, int java, int dbms,
                   int dsa, int maths, int english) {
        this.id=id; this.name=name; this.section=section;
        this.java=java; this.dbms=dbms; this.dsa=dsa; this.maths=maths; this.english=english;
    }
    public String getId(){return id;} public String getName(){return name;}
    public String getSection(){return section;} public int getJava(){return java;}
    public int getDbms(){return dbms;} public int getDsa(){return dsa;}
    public int getMaths(){return maths;} public int getEnglish(){return english;}
    public int getTotal(){return java+dbms+dsa+maths+english;}
    public double getPercentage(){return getTotal()/5.0;}
    public String getGrade(){
        double p=getPercentage();
        if(p>=90)return "A+"; if(p>=80)return "A"; if(p>=70)return "B";
        if(p>=60)return "C"; if(p>=50)return "D"; return "F";
    }
    public String getStatus(){return getPercentage()<50?"Needs Support":"On Track";}
}
