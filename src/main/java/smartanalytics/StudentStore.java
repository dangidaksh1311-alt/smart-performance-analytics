package smartanalytics;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class StudentStore {
    private final Path file=Paths.get("data","students.csv");
    public StudentStore(){
        try {
            Files.createDirectories(file.getParent());
            if(Files.notExists(file)){
                Files.writeString(file,"id,name,section,java,dbms,dsa,maths,english\n",StandardCharsets.UTF_8);
                saveAll(sampleData());
            }
        } catch(IOException e){throw new RuntimeException("Unable to initialize data file: "+e.getMessage(),e);}
    }
    public List<Student> load(){
        List<Student> list=new ArrayList<>();
        try(BufferedReader r=Files.newBufferedReader(file,StandardCharsets.UTF_8)){
            r.readLine(); String line;
            while((line=r.readLine())!=null){
                if(line.isBlank())continue;
                String[] a=parse(line);
                if(a.length==8) list.add(new Student(a[0],a[1],a[2],
                    Integer.parseInt(a[3]),Integer.parseInt(a[4]),Integer.parseInt(a[5]),
                    Integer.parseInt(a[6]),Integer.parseInt(a[7])));
            }
        }catch(IOException|NumberFormatException e){throw new RuntimeException("Unable to read data: "+e.getMessage(),e);}
        return list;
    }
    public void saveAll(List<Student> list){
        try(BufferedWriter w=Files.newBufferedWriter(file,StandardCharsets.UTF_8)){
            w.write("id,name,section,java,dbms,dsa,maths,english\n");
            for(Student s:list){
                StringJoiner j=new StringJoiner(",");
                for(String v:new String[]{s.getId(),s.getName(),s.getSection(),
                    ""+s.getJava(),""+s.getDbms(),""+s.getDsa(),""+s.getMaths(),""+s.getEnglish()})
                    j.add(csv(v));
                w.write(j.toString());w.newLine();
            }
        }catch(IOException e){throw new RuntimeException("Unable to save data: "+e.getMessage(),e);}
    }
    private String csv(String s){return "\""+s.replace("\"","\"\"")+"\"";}
    private String[] parse(String line){
        List<String> out=new ArrayList<>(); StringBuilder b=new StringBuilder(); boolean q=false;
        for(int i=0;i<line.length();i++){
            char c=line.charAt(i);
            if(c=='"'){if(q&&i+1<line.length()&&line.charAt(i+1)=='"'){b.append('"');i++;}else q=!q;}
            else if(c==','&&!q){out.add(b.toString());b.setLength(0);}else b.append(c);
        }out.add(b.toString());return out.toArray(String[]::new);
    }
    private List<Student> sampleData(){
        return new ArrayList<>(List.of(
            new Student("SPA101","Aarav Sharma","CSE-A",92,88,95,84,90),
            new Student("SPA102","Ananya Verma","CSE-A",86,91,89,94,88),
            new Student("SPA103","Vivaan Gupta","CSE-B",74,78,69,82,76),
            new Student("SPA104","Diya Singh","CSE-A",65,72,70,68,74),
            new Student("SPA105","Aditya Kumar","CSE-B",48,55,44,51,59),
            new Student("SPA106","Ishita Mehta","CSE-B",81,84,87,79,91)
        ));
    }
}
