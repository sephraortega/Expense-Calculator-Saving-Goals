//**Draft 1, no changes made */
package personal;
import java.util.*;
import java.time.*;

public class Main {

 static Scanner in=new Scanner(System.in);

 static String ask(String s)
    {
    System.out.print(s);
    return in.nextLine().trim();
    }

 public static void main(String[] args)
    throws Exception
    {
  Database.init();
  System.out.println("Personal Expense Planner — local SQLite");
  long user=ask("1 Register / 2 Login: ").equals("1")?Auth.register(ask("Username: "),
  ask("Password: ")):Auth.login(ask("Username: "),
  ask("Password: "));

  long ledger=0;
  while(true)
    {
   System.out.println("\\n1 Create ledger  2 Select ledger  3 Dashboard  4 Deposit  5 Expense  6 History  7 Hourly calculator  8 Custom allocation  9 Savings goals  10 Create savings goal  11 Contribute to goal  12 Exit  13 Tax arithmetic calculator  14 Release completed goal  15 Configure tax estimates");
   try{switch(ask("> "))
        {
    case "1"->{ledger=Planner.ledger(user,ask("Ledger name: "),
        ask("Plan (50/30/20, 60/30/10, 80/10/10): "));
        System.out.println("Created ledger #"+ledger);}

    case "2"->{ledger=Long.parseLong(ask("Ledger ID: "));}

    case "3"->{require(ledger);Planner.dashboard(ledger);}

    case "4"->{require(ledger);
        long amt=Money.cents(ask("Deposit amount: "));
        String date=date();Planner.deposit(ledger,amt,date,ask("Description: "));} 

    case "5"->{require(ledger);String cat=ask("Category: ");
        long amt=Money.cents(ask("Expense amount: "));
        Planner.expense(ledger,cat,amt,date(),ask("Description: "));}

    case "6"->{require(ledger);Planner.history(ledger);}

    case "7"->{System.out.println("Estimated gross pay: "+Money.show(Planner.hourlyPay(ask("Hourly rate: "),
        ask("Hours: "),ask("Minutes: "))));}

    case "8"->{require(ledger);
        Map<String,Integer> m=new LinkedHashMap<>();
        while(true){String n=ask("Category name (blank ends): ");
        if(n.isBlank())break;
        m.put(n,Integer.parseInt(ask("Percentage (multiple of 5): ")));
        }Planner.customPlan(ledger,m);}

    case "9"->{require(ledger);SavingsGoals.list(ledger);}

    case "10"->{require(ledger);createGoal(ledger);}

    case "11"->{require(ledger);
        long id=Long.parseLong(ask("Goal ID: "));
        long amount=Money.cents(ask("Contribution amount: "));
        String d=date();
        String mode=ask("Funding mode of goal (PRE_ALLOCATION or LOCKED_CATEGORY): ").toUpperCase();
        if(mode.equals("LOCKED_CATEGORY"))SavingsGoals.contributeFromCategory(ledger,id,ask("Source category: "),amount,d);
        else{long gross=Money.cents(ask("Gross deposit amount (includes contribution): "));
        SavingsGoals.contributeBeforeAllocation(ledger,id,gross,amount,d,ask("Deposit description: "));}}

    case "12"->{return;}

    case "15"->{require(ledger);
        boolean on=ask("Enable tax estimates? (y/n): ").equalsIgnoreCase("y");
        int incomeBp=Integer.parseInt(ask("Income-tax estimate in basis points (e.g. 10% = 1000): "));
        int salesBp=Integer.parseInt(ask("Sales-tax estimate in basis points (e.g. 0.8% = 80): "));
        Planner.configureTaxes(ledger,incomeBp,salesBp,on);
        System.out.println("Tax settings saved.");}

    case "14"->{require(ledger);
        SavingsGoals.releaseCompleted(ledger,Long.parseLong(ask("Completed goal ID: ")),ask("Destination category: "));
        System.out.println("Completed goal funds released to category.");}

    case "13"->{long base=Money.cents(ask("Base amount: "));
        int bp=Integer.parseInt(ask("Sales-tax rate in basis points (0.8% = 80; 8% = 800): "));
        long total=Planner.salesTaxTotal(base,bp);
        System.out.println("Total including tax: "+Money.show(total)+" (tax: "+Money.show(total-base)+")");
        int incomeBp=Integer.parseInt(ask("Optional income-tax estimate basis points (0 for none): "));
        System.out.println("Net after income-tax estimate: "+Money.show(Planner.netAfterIncomeTax(base,incomeBp)));}

    default->System.out.println("Unknown option.");

   }}catch(Exception e){System.out.println("ERROR: "+e.getMessage());}
    }

        }

 static void createGoal(long ledger)throws Exception
 {

  String name=ask("Goal name: ");
  long target=Money.cents(ask("Target amount: "));

  String strategy=ask("1 Reach goal by a date / 2 Estimate time from income: ");

  String mode=ask("Funding: 1 reserve from each deposit before percentage allocation / 2 transfer from an existing category into locked goal (enter 1 or 2): ").equals("1")?"PRE_ALLOCATION":"LOCKED_CATEGORY";

  boolean editable=ask("Allow goal edits after creation? (y/n): ").equalsIgnoreCase("y");

    if(strategy.equals("1")){
   LocalDate deadline=LocalDate.parse(ask("Target date YYYY-MM-DD: "));

   long id=SavingsGoals.createDeadline(ledger,name,target,deadline,mode,editable);

   System.out.println("Created goal #"+id);
   System.out.println(SavingsGoals.deadlineAmounts(target,0,LocalDate.now(),deadline));

    }else
        {

   String freq=ask("Income frequency HOURLY/DAILY/WEEKLY/MONTHLY/YEARLY: ").toUpperCase();

   long income=Money.cents(ask(freq.equals("HOURLY")?"Hourly rate: ":"Income amount per "+freq.toLowerCase()+": "));

   double hours=freq.equals("HOURLY")?Double.parseDouble(ask("Hours worked per week (used for annual projection): ")):0;

   long id=SavingsGoals.createIncome(ledger,name,target,income,freq,hours,mode,editable);

   String forecastFreq=freq.equals("HOURLY")?"HOURLY":freq;

   System.out.println("Created goal #"+id);

   System.out.println(SavingsGoals.incomeTime(target,income,forecastFreq,hours));
        }
 }
 static String date()
    {
        String d=ask("Date YYYY-MM-DD (blank=today): ");
 return d.isBlank()?LocalDate.now().toString():LocalDate.parse(d).toString();
     }
 static void require(long id)
        {
    if(id<=0)throw new IllegalStateException("Create or select a ledger first.");
     }
}
