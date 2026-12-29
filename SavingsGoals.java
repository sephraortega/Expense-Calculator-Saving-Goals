/**Draft 1, no changes have been made. Recommended next step to reduce nesting. create multipuile classes&methods as needed*/

package personal;

import java.sql.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Savings-goal calculations and locked-balance tracking; money is stored in cents. */
public final class SavingsGoals 
{
   private SavingsGoals() {}
    public record Goal(long id,
      String name,
      long target,
      long saved,
      String strategy,
      String fundingMode,
     String deadline,
     String frequency,
     boolean editable,
     String status) {}

 public static long createDeadline(
  long ledger,
  String name,
  long target,
  LocalDate deadline,
  String mode,
  boolean editable)
  throws Exception
  {
      validate(name,target,mode);
       if(deadline==null||!deadline.isAfter(LocalDate.now()))
        throw new IllegalArgumentException("Choose a future deadline.");
        try(Connection c=Database.connect();
        PreparedStatement p=c.prepareStatement("INSERT INTO savings_goals(ledger_id,name,target_cents,strategy,funding_mode,deadline,editable) VALUES(?,?,?,'DEADLINE',?,?,?)",
        Statement.RETURN_GENERATED_KEYS))
        {
          p.setLong(1,ledger);
          p.setString(2,name);
          p.setLong(3,target);
          p.setString(4,mode);
          p.setString(5,deadline.toString());
          p.setInt(6,editable?1:0);
          p.executeUpdate();
            try(ResultSet r=p.getGeneratedKeys())
            {
            r.next();
            long id=r.getLong(1);
            Planner.log(c,ledger,"Created deadline savings goal "+name+" target "+Money.show(target));
            return id;
            }
          }
    }
 public static long createIncome(long ledger,
  String name,
  long target,
  long income,
  String frequency,
  double hours,
  String mode,
  boolean editable)
  throws Exception
  {
    validate(name,target,mode);
     if(income<=0)
      throw new IllegalArgumentException("Income must be positive.");
      if(!Set.of("HOURLY","DAILY","WEEKLY","MONTHLY","YEARLY").contains(frequency))
        throw new IllegalArgumentException("Invalid income frequency.");
      if(frequency.equals("HOURLY")&&hours<=0)
        throw new IllegalArgumentException("Hourly income requires hours worked per period.");
      if(!frequency.equals("HOURLY")&&hours!=0)
        throw new IllegalArgumentException("Hours are only entered for hourly income.");
      try(Connection c=Database.connect();
      PreparedStatement p=c.prepareStatement(
         "INSERT INTO savings_goals(ledger_id,name,target_cents,strategy,funding_mode,income_cents,income_frequency,hours_per_period,editable) VALUES(?,?,?,'INCOME',?,?,?,?,?)",
         Statement.RETURN_GENERATED_KEYS))
         {
           p.setLong(1,ledger);
           p.setString(2,name);
           p.setLong(3,target);
           p.setString(4,mode);
           p.setLong(5,income);
           p.setString(6,frequency);
           p.setDouble(7,hours);
           p.setInt(8,editable?1:0);
           p.executeUpdate();
             try(ResultSet r=p.getGeneratedKeys())
             {
              r.next();
              long id=r.getLong(1);
              Planner.log(c,ledger,"Created income-based savings goal "+name+" target "+Money.show(target));
              return id;
            }
          }
    }
   public static String deadlineAmounts(long target,long saved,LocalDate start,LocalDate end)
   {
      long remaining=target-saved,days=ChronoUnit.DAYS.between(start,end);
      if(remaining<0||days<=0)
       throw new IllegalArgumentException("Invalid remaining goal or deadline.");
         long weeks=(days+6)/7,months=(days+29)/30,years=(days+364)/365;
       return "Required deposits: daily "+Money.show(ceil(remaining,days))+" | weekly "+Money.show(ceil(remaining,weeks))+
        " | monthly "+Money.show(ceil(remaining,months))+" | yearly "+Money.show(ceil(remaining,years))+
        ". Monthly/yearly periods use 30/365-day planning approximations.";
    }
   public static String incomeTime(long remaining,long income,String frequency,double hours)
   {
      if(remaining<0||income<=0)
        throw new IllegalArgumentException("Invalid goal remainder or income.");
      double annual=switch(frequency){
        case "HOURLY"->income*hours*52.0;
        case "DAILY"->income*260.0;
        case "WEEKLY"->income*52.0;
        case "MONTHLY"->income*12.0;
        case "YEARLY"->(double)income;
        default->throw new IllegalArgumentException("Invalid frequency.");
      };
      double years=remaining/annual,days=years*365.2425;
       return String.format(Locale.US,"At 100%% of stated gross income saved: %.1f days, %.1f weeks, %.1f months, %.2f years. This is a theoretical estimate; actual results depend on the share of income saved.",days,days/7,years*12,years);
    }

 /** Withholds a contribution from a gross deposit before allocating the remainder by category percentages. */

 public static void contributeBeforeAllocation(long ledger,long goal,long gross,long contribution,String date,String desc)
  throws Exception{
    if(gross<=0||contribution<0||contribution>gross)
      throw new IllegalArgumentException("Contribution must be between zero and the deposit.");
    try(Connection c=Database.connect())
      {c.setAutoCommit(false);
        try{
           verifyGoal(c,ledger,goal,"PRE_ALLOCATION",contribution);
             int taxRate=0;boolean taxOn=false;
    try(PreparedStatement s=c.prepareStatement("SELECT income_tax_bp,taxes_on FROM ledgers WHERE id=?"))
      {
        s.setLong(1,ledger);
        try(ResultSet r=s.executeQuery())
          {
          if(r.next())
            {
              taxRate=r.getInt(1);taxOn=r.getInt(2)==1;
            }
          }
       }
   long afterTax=taxOn?Planner.netAfterIncomeTax(gross,taxRate):gross;
    if(contribution>afterTax)
      throw new IllegalArgumentException("Goal contribution cannot exceed the deposit remaining after configured income-tax estimate.");
   long net=afterTax-contribution; 
   if(net>0)allocate(c,ledger,net,date,desc);
   record(c,ledger,goal,contribution,date,"Withheld from gross deposit before percentage allocation");
   c.commit();
           }
  catch(Exception e){c.rollback();throw e;}
      }
 }

 /** Moves funds from a normal category into a separately locked goal balance. */

 public static void contributeFromCategory(long ledger,long goal,String category,long amount,String date)
 throws Exception{
    if(amount<=0)throw new IllegalArgumentException("Contribution must be positive.");
  try(Connection c=Database.connect()){c.setAutoCommit(false);
    try{
       verifyGoal(c,ledger,goal,"LOCKED_CATEGORY",amount);
       long cid=Planner.categoryId(c,ledger,category);
    try(PreparedStatement q=c.prepareStatement("SELECT balance_cents FROM categories WHERE id=?"))
    {q.setLong(1,cid);
      try(ResultSet r=q.executeQuery())
      {
        if(!r.next()||r.getLong(1)<amount)
          throw new IllegalArgumentException("Insufficient funds in category.");
      }
    }
   try(PreparedStatement u=c.prepareStatement("UPDATE categories SET balance_cents=balance_cents-? WHERE id=?"))
   {
    u.setLong(1,amount);
    u.setLong(2,cid);
    u.executeUpdate();
   }
   record(c,ledger,goal,amount,date,"Transferred from category "+category+" into locked savings goal");
   c.commit();
  }catch(Exception e){c.rollback();throw e;}}
 }
 public static void edit(long ledger,long goal,String name,long target,LocalDate deadline)
 throws Exception{
  if(name==null||name.isBlank()||target<=0)
    throw new IllegalArgumentException("Name and positive target required.");
  try(Connection c=Database.connect()){c.setAutoCommit(false);
    try{
       try(PreparedStatement q=c.prepareStatement("SELECT editable,saved_cents,strategy FROM savings_goals WHERE id=? AND ledger_id=?"))
        {
          q.setLong(1,goal);
          q.setLong(2,ledger);
          try(ResultSet r=q.executeQuery())
          {
            if(!r.next())throw new IllegalArgumentException("Goal not found.");
            if(r.getInt(1)!=1)throw new IllegalStateException("This goal was created as non-editable.");
            if(target<r.getLong(2))throw new IllegalArgumentException("Target cannot be below amount already saved.");
            if(r.getString(3).equals("DEADLINE")&&(deadline==null||!deadline.isAfter(LocalDate.now())))
              throw new IllegalArgumentException("New deadline must be in the future.");
          }
        }
      try(PreparedStatement u=c.prepareStatement("UPDATE savings_goals SET name=?,target_cents=?,deadline=CASE WHEN strategy='DEADLINE' THEN ? ELSE deadline END WHERE id=? AND ledger_id=?"))
      {
        u.setString(1,name);
        u.setLong(2,target);
        u.setString(3,deadline==null?null:deadline.toString());
        u.setLong(4,goal);
        u.setLong(5,ledger);
        u.executeUpdate();
      }
    Planner.log(c,ledger,"Edited savings goal #"+goal);
    c.commit();
    }
    catch(Exception e){c.rollback();throw e;}}
 }

 /** Releases completed locked funds into a selected spendable category. */

 public static void releaseCompleted(long ledger,long goal,String destinationCategory)
 throws Exception{
    try(Connection c=Database.connect())
    {c.setAutoCommit(false);
      try{
         long saved;
         String status;
            try(PreparedStatement q=c.prepareStatement("SELECT saved_cents,status FROM savings_goals WHERE id=? AND ledger_id=?"))
            {
              q.setLong(1,goal);
              q.setLong(2,ledger);
              try(ResultSet r=q.executeQuery())
              {
                if(!r.next())
                  throw new IllegalArgumentException("Goal not found.");
                saved=r.getLong(1);
                status=r.getString(2);
              }
            }
        if(!status.equals("COMPLETED"))
          throw new IllegalStateException("Goal funds may be released only after the target is reached.");
           long cid=Planner.categoryId(c,ledger,destinationCategory);
        try(PreparedStatement u=c.prepareStatement("UPDATE categories SET balance_cents=balance_cents+? WHERE id=?"))
        {
          u.setLong(1,saved);
          u.setLong(2,cid);
          u.executeUpdate();
        }
         try(PreparedStatement u=c.prepareStatement("UPDATE savings_goals SET status='RELEASED' WHERE id=?"))
         {
          u.setLong(1,goal);
          u.executeUpdate();
        }
       Planner.log(c,ledger,"Released completed savings goal #"+goal+" ("+Money.show(saved)+") to category "+destinationCategory);
       c.commit(); 
         }
      catch(Exception e)
      {
        c.rollback();
        throw e;
      }
    }
 }
 public static void list(long ledger)
 throws Exception{
    try(Connection c=Database.connect();
    PreparedStatement p=c.prepareStatement("SELECT id,name,target_cents,saved_cents,strategy,funding_mode,deadline,income_frequency,editable,status FROM savings_goals WHERE ledger_id=? ORDER BY id"))
    {
       p.setLong(1,ledger);
       try(ResultSet r=p.executeQuery())
       {
        System.out.println("--- SAVINGS GOALS (goal balances are locked) ---");
        while(r.next())System.out.printf("#%d %s: %s / %s | %s | %s | %s | editable=%s | %s%n",
        r.getLong(1),
        r.getString(2),
        Money.show(r.getLong(4)),
        Money.show(r.getLong(3)),
        r.getString(5),
        r.getString(6),
        r.getString(7)==null?r.getString(8):r.getString(7),r.getInt(9)==1?"yes":"no",r.getString(10));
      }
    }
   }
 private static void verifyGoal(Connection c,long ledger,long goal,String mode,long amount)
 throws Exception
 {
    try(PreparedStatement q=c.prepareStatement("SELECT target_cents,saved_cents,funding_mode,status FROM savings_goals WHERE id=? AND ledger_id=?"))
    {
      q.setLong(1,goal);
      q.setLong(2,ledger);
      try(ResultSet r=q.executeQuery())
      {
        if(!r.next())
          throw new IllegalArgumentException("Goal not found.");
        if(!r.getString(3).equals(mode)||!r.getString(4).equals("ACTIVE"))
          throw new IllegalArgumentException("Goal is not active or uses a different funding mode.");
        if(amount>r.getLong(1)-r.getLong(2))
          throw new IllegalArgumentException("Contribution exceeds remaining goal amount.");
      }
    }
 }
 private static void allocate(Connection c,long ledger,long amount,String date,String desc)
 throws Exception
 {
    List<long[]> rows=new ArrayList<>();
    long total=0;
    try(PreparedStatement q=c.prepareStatement("SELECT id,percent FROM categories WHERE ledger_id=? ORDER BY id"))
    {
      q.setLong(1,ledger);
      try(ResultSet r=q.executeQuery())
      {
        while(r.next())
          {
            long a=amount*r.getInt(2)/100;
            rows.add(new long[]
              {
                r.getLong(1),a
              });
              total+=a;
          }
      }
    }
    if(rows.isEmpty())
      throw new IllegalStateException("No allocation categories exist.");
      for(int i=0;i<rows.size();i++)
        {
          long[] x=rows.get(i);
          long a=x[1]+(i==rows.size()-1?amount-total:0);
          try(PreparedStatement u=c.prepareStatement("UPDATE categories SET balance_cents=balance_cents+? WHERE id=?"))
          {
            u.setLong(1,a);
            u.setLong(2,x[0]);
            u.executeUpdate();
          }
        }
      try(PreparedStatement t=c.prepareStatement("INSERT INTO transactions(ledger_id,kind,amount_cents,date,description) VALUES(?,'DEPOSIT',?,?,?)"))
      {
        t.setLong(1,ledger);
        t.setLong(2,amount);
        t.setString(3,date);
        t.setString(4,desc);
        t.executeUpdate();
      }
 }
 private static void record(Connection c,long ledger,long goal,long amount,String date,String detail)
 throws Exception{
    try(PreparedStatement u=c.prepareStatement("UPDATE savings_goals SET saved_cents=saved_cents+?,status=CASE WHEN saved_cents+?>=target_cents THEN 'COMPLETED' ELSE 'ACTIVE' END WHERE id=?"))
    {
      u.setLong(1,amount);
      u.setLong(2,amount);
      u.setLong(3,goal);
      u.executeUpdate();
    }
    try(PreparedStatement e=c.prepareStatement("INSERT INTO savings_goal_events(goal_id,ledger_id,event_date,amount_cents,detail) VALUES(?,?,?,?,?)"))
    {
      e.setLong(1,goal);
      e.setLong(2,ledger);
      e.setString(3,date);
      e.setLong(4,amount);
      e.setString(5,detail);
      e.executeUpdate();
    }
  Planner.log(c,ledger,"Savings goal #"+goal+" contribution "+Money.show(amount)+": "+detail);
 }
 private static void validate(String name,long target,String mode)
 {
  if(name==null||name.isBlank()||target<=0)
    throw new IllegalArgumentException("Goal name and positive target required.");
  if(!Set.of("PRE_ALLOCATION","LOCKED_CATEGORY").contains(mode))
    throw new IllegalArgumentException("Invalid funding mode.");
  }
 private static long ceil(long a,long b){return (a+b-1)/b;}
}
