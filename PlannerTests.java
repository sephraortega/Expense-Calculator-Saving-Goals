/**Draft 1, no changes made*/

package personal;
import java.time.*;
import java.nio.file.*;

/** Executable smoke tests. Run with: mvn test-compile exec:java -Dexec.mainClass=personal.PlannerTests */

public class PlannerTests {
 public static void main(String[] args)
 throws Exception{
      if(Money.cents("12.34")!=1234)
        throw new AssertionError("cents conversion");
      try{Money.cents("-1");
      throw new AssertionError("negative amount accepted");
        }catch(IllegalArgumentException expected){}
      try
      {
        Planner.customPlan(-1,java.util.Map.of("A",45,"B",45));
        throw new AssertionError("invalid plan accepted");
        }
         catch(IllegalArgumentException expected){}
      if(Planner.hourlyPay("20.00","2","30")!=5000)
        throw new AssertionError("hourly calculator");
      if(Planner.salesTaxTotal(15000,80)!=15120)
        throw new AssertionError("0.8% sales tax must total $151.20 on $150");
      if(Planner.salesTaxTotal(15000,800)!=16200)
        throw new AssertionError("8% sales tax must total $162.00 on $150");
      if(Planner.netAfterIncomeTax(15000,800)!=13800)
        throw new AssertionError("income tax estimate");
  String daily=SavingsGoals.deadlineAmounts(10000,0,LocalDate.of(2027,1,1),LocalDate.of(2027,1,11));
    if(!daily.contains("daily $10.00"))
        throw new AssertionError("deadline projection");
  String forecast=SavingsGoals.incomeTime(520000,10000,"WEEKLY",0);
    if(!forecast.contains("52.2 weeks"))
        throw new AssertionError("income projection");
      try{SavingsGoals.createIncome(-1,"test",100,100,"HOURLY",0,"PRE_ALLOCATION",false);
        throw new AssertionError("hourly income accepted without hours");
    }catch(IllegalArgumentException expected){}
      try{Auth.register("test-user-invalid","weak");
      throw new AssertionError("weak password accepted");
    }catch(IllegalArgumentException expected){}
      System.out.println("All smoke tests passed.");
 }
}
