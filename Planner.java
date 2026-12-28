/**Draft 1, no changes made*/

package personal;
import java.sql.*;
import java.time.*;
import java.util.*;

public class Planner {
 static void log(Connection c,long l,String msg)
 throws SQLException{
    try(PreparedStatement p=c.prepareStatement("INSERT INTO history(ledger_id,detail) VALUES(?,?)"))
    {
        p.setLong(1,l);p.setString(2,msg);p.executeUpdate();
    }
}

 static long ledger(long user,String name,String plan)
 throws Exception{
    Map<String,Integer> m=plan(plan);
    try(Connection c=Database.connect()){
        c.setAutoCommit(false);
        try(PreparedStatement p=c.prepareStatement("INSERT INTO ledgers(user_id,name,plan) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS))
        {
            p.setLong(1,user);
            p.setString(2,name);
            p.setString(3,plan);
            p.executeUpdate();
            try(ResultSet r=p.getGeneratedKeys())
            {
                if(!r.next())
                    throw new SQLException("Ledger ID was not generated.");
                long id=r.getLong(1);
                for(var e:m.entrySet())
                    try(PreparedStatement q=c.prepareStatement("INSERT INTO categories(ledger_id,name,percent) VALUES(?,?,?)"))
                {
                    q.setLong(1,id);
                    q.setString(2,e.getKey());
                    q.setInt(3,e.getValue());
                    q.executeUpdate();
                }
                log(c,id,"Created ledger with plan "+plan);
                c.commit();
                return id;
            }
        }
        catch(Exception e)
        {
            c.rollback();
            throw e;
        }
    }
}

 static Map<String,Integer> 
 plan(String p){Map<String,Integer> m=new LinkedHashMap<>();
    switch(p)
    {
        case "50/30/20"->
        {
            m.put("Needs",50);
            m.put("Wants",30);
            m.put("Savings",20);
        }
        case "60/30/10"->
        {
            m.put("Needs",60);
            m.put("Wants",30);
            m.put("Savings",10);
        }
        case "80/10/10"->
        {
            m.put("Needs",80);
            m.put("Wants",10);
            m.put("Savings",10);
        }
        default->
        throw new IllegalArgumentException("Plan must be 50/30/20, 60/30/10, or 80/10/10.");
    }
    return m;
}

 static void customPlan(long l,Map<String,Integer> m)
 throws Exception
 {
    if(m.isEmpty()||m.values().stream().anyMatch(v->v<=0||v%5!=0)||m.values().stream().mapToInt(v->v).sum()!=100)
        throw new IllegalArgumentException("Custom percentages must be positive multiples of 5 and total exactly 100.");

  
    Set<String> names=new HashSet<>();
    for(String name:m.keySet())
        {
            if(name==null||name.isBlank()||!names.add(name.trim().toLowerCase(Locale.ROOT)))
                throw new IllegalArgumentException("Category names must be nonblank and unique, ignoring case.");
            }

  try(Connection c=Database.connect())
  {
        c.setAutoCommit(false);
        try
    {
        try(PreparedStatement z=c.prepareStatement("UPDATE categories SET percent=0 WHERE ledger_id=?"))
        {
            z.setLong(1,l);
            z.executeUpdate();
        }
        for(var e:m.entrySet())
            {
                int updated;
                try(PreparedStatement u=c.prepareStatement("UPDATE categories SET percent=? WHERE ledger_id=? AND lower(name)=lower(?)"))
                {
                    u.setInt(1,e.getValue());
                    u.setLong(2,l);
                    u.setString(3,e.getKey().trim());
                    updated=u.executeUpdate();
                }
            if(updated==0)try(PreparedStatement p=c.prepareStatement("INSERT INTO categories(ledger_id,name,percent) VALUES(?,?,?)"))
                {
                    p.setLong(1,l);
                    p.setString(2,e.getKey().trim());
                    p.setInt(3,e.getValue());
                    p.executeUpdate();
                }
            }
    log(c,l,"Updated allocation percentages while preserving existing category balances: "+m);
        c.commit();
  
    }
    catch(Exception e)
    {
        c.rollback();
        throw e;
    }
}

 }

 static void deposit(long l,long cents,String date,String desc)
 throws Exception
    {

  try(Connection c=Database.connect())
         {
    c.setAutoCommit(false);
    try
        {
               int rate=0;boolean enabled=false;
                  try(PreparedStatement s=c.prepareStatement("SELECT income_tax_bp,taxes_on FROM ledgers WHERE id=?"))
                  {
                    s.setLong(1,l);
                    try(ResultSet r=s.executeQuery())
                    {
                        if(!r.next())throw new IllegalArgumentException("Ledger not found.");
                        rate=r.getInt(1);
                        enabled=r.getInt(2)==1;
                    }
                }
                   long tax=enabled?cents-netAfterIncomeTax(cents,rate):0;
                   long net=cents-tax;
                      List<long[]> rows=new ArrayList<>();
                      long allocated=0;
                         try(PreparedStatement q=c.prepareStatement("SELECT id,percent FROM categories WHERE ledger_id=? ORDER BY id"))
                         {
                            q.setLong(1,l);
                            try(ResultSet r=q.executeQuery())
                            {
                                while(r.next())
                                    {
                                        long amount=net*r.getInt(2)/100;allocated+=amount;rows.add(new long[]
                                            {r.getLong(1),amount});
                                    }
                             }
                        }
                       if(rows.isEmpty())throw new IllegalStateException("No allocation categories exist.");
                          for(int i=0;i<rows.size();i++)
                            {
                                long[] z=rows.get(i);
                                long amount=z[1]+(i==rows.size()-1?net-allocated:0);
                                try(PreparedStatement u=c.prepareStatement("UPDATE categories SET balance_cents=balance_cents+? WHERE id=?"))
                                {
                                    u.setLong(1,amount);
                                    u.setLong(2,z[0]);
                                    u.executeUpdate();
                                }
                            }
                        try(PreparedStatement p=c.prepareStatement("INSERT INTO transactions(ledger_id,kind,amount_cents,date,description) VALUES(?,'DEPOSIT',?,?,?)"))
                        {
                            p.setLong(1,l);
                            p.setLong(2,net);
                            p.setString(3,date);
                            p.setString(4,desc+" | gross="+Money.show(cents)+", income-tax estimate="+Money.show(tax));
                            p.executeUpdate();
                        }
                    log(c,l,"Gross deposit "+Money.show(cents)+", estimated income tax "+Money.show(tax)+", net allocated "+Money.show(net));
                    c.commit();
                    
        }
    catch(Exception e)
        {c.rollback();throw e;}
        }
 }

 static long categoryId(Connection c,long l,String name)
 throws Exception
    {
        try(PreparedStatement p=c.prepareStatement("SELECT id FROM categories WHERE ledger_id=? AND lower(name)=lower(?)"))
        {
        p.setLong(1,l);
        p.setString(2,name);
        try(ResultSet r=p.executeQuery())
            {
               if(r.next())return r.getLong(1);
             }
        }
        throw new IllegalArgumentException("Category not found.");
    }

 static void expense(long l,String cat,long cents,String date,String desc)
 throws Exception
    {
          try(Connection c=Database.connect())
          {
            c.setAutoCommit(false);
            try
                {
                   long id=categoryId(c,l,cat);
                   int rate=0;boolean enabled=false;
                      try(PreparedStatement s=c.prepareStatement("SELECT sales_tax_bp,taxes_on FROM ledgers WHERE id=?"))
                      {
                        s.setLong(1,l);
                        try(ResultSet r=s.executeQuery())
                        {
                            if(!r.next())throw new IllegalArgumentException("Ledger not found.");
                            rate=r.getInt(1);
                            enabled=r.getInt(2)==1;
                        }
                    }
                   long total=enabled?salesTaxTotal(cents,rate):cents;long tax=total-cents;
                   try(PreparedStatement q=c.prepareStatement("SELECT balance_cents FROM categories WHERE id=?"))
                   {
                    q.setLong(1,id);
                    try(ResultSet r=q.executeQuery())
                        {
                            if(!r.next()||r.getLong(1)<total)
                            throw new IllegalArgumentException("Insufficient funds in this category for expense plus configured sales-tax estimate; categories cannot borrow.");
                        }
                    }
                   try(PreparedStatement u=c.prepareStatement("UPDATE categories SET balance_cents=balance_cents-? WHERE id=?"))
                    {
                        u.setLong(1,total);
                        u.setLong(2,id);
                        u.executeUpdate();
                    }
                   try(PreparedStatement p=c.prepareStatement("INSERT INTO transactions(ledger_id,category_id,kind,amount_cents,date,description) VALUES(?,?,'EXPENSE',?,?,?)"))
                   {
                        p.setLong(1,l);
                        p.setLong(2,id);
                        p.setLong(3,total);
                        p.setString(4,date);
                        p.setString(5,desc+" | base="+Money.show(cents)+", sales-tax estimate="+Money.show(tax));
                        p.executeUpdate();
                    }
                   log(c,l,"Expense from "+cat+": base "+Money.show(cents)+", sales-tax estimate "+Money.show(tax)+", total deduction "+Money.show(total));
                   c.commit();
                }
            catch(Exception e)
            {
                c.rollback();
                throw e;
            }
        }
     }

 static void dashboard(long l)
 throws Exception
    {
        try(Connection c=Database.connect();
        PreparedStatement p=c.prepareStatement("SELECT name,percent,balance_cents FROM categories WHERE ledger_id=? ORDER BY id"))
        {
            p.setLong(1,l);
            try(ResultSet r=p.executeQuery())
            {
                long total=0;
                System.out.println("--- CATEGORY BALANCES ---");
                while(r.next())
                    {
                        long b=r.getLong(3);
                        total+=b;
                        System.out.printf("%s (%d%%): %s%n",r.getString(1),r.getInt(2),Money.show(b));
                    }
                    System.out.println("Total: "+Money.show(total));
            }
        }
    }

 static void history(long l)throws Exception{try(Connection c=Database.connect();
    PreparedStatement p=c.prepareStatement("SELECT date,detail FROM history WHERE ledger_id=? ORDER BY id DESC LIMIT 100"))
    {
        p.setLong(1,l);
        try(ResultSet r=p.executeQuery())
        {
            while(r.next())System.out.println(r.getString(1)+" | "+r.getString(2));
        }
    }
}
 static void configureTaxes(long l,int incomeBp,int salesBp,boolean on)
 throws Exception
    {
        if(incomeBp<0||incomeBp>10000||salesBp<0||salesBp>10000)
            throw new IllegalArgumentException("Tax rates must be 0-100% in basis points.");
        try(Connection c=Database.connect();
        PreparedStatement p=c.prepareStatement("UPDATE ledgers SET income_tax_bp=?,sales_tax_bp=?,taxes_on=? WHERE id=?"))
        {
            p.setInt(1,incomeBp);
            p.setInt(2,salesBp);
            p.setInt(3,on?1:0);
            p.setLong(4,l);
            p.executeUpdate();
            log(c,l,"Tax settings updated; enabled="+on);
        }
    }
 static long hourlyPay(String rate,String hours,String minutes)
    {
        long rateCents=Money.cents(rate);
        java.math.BigDecimal h=new java.math.BigDecimal(hours),m=new java.math.BigDecimal(minutes);
            if(h.signum()<0||m.signum()<0||m.compareTo(new java.math.BigDecimal("60"))>=0)
                throw new IllegalArgumentException("Hours must be nonnegative and minutes 0-59.");
                java.math.BigDecimal totalHours=h.add(m.divide(new java.math.BigDecimal("60"),10,java.math.RoundingMode.HALF_UP));
             return java.math.BigDecimal.valueOf(rateCents).multiply(totalHours).setScale(0,java.math.RoundingMode.HALF_UP).longValueExact();
    }
 static long salesTaxTotal(long baseCents,int rateBasisPoints)
    {
        if(baseCents<0||rateBasisPoints<0||rateBasisPoints>10000)
            throw new IllegalArgumentException("Invalid base amount or tax rate.");
        long tax=Math.floorDiv(Math.addExact(Math.multiplyExact(baseCents,(long)rateBasisPoints),5000),10000);
        return Math.addExact(baseCents,tax);
    }
 static long netAfterIncomeTax(long grossCents,int rateBasisPoints)
    {
        if(grossCents<0||rateBasisPoints<0||rateBasisPoints>10000)
            throw new IllegalArgumentException("Invalid gross amount or tax rate.");
        long tax=Math.floorDiv(Math.addExact(Math.multiplyExact(grossCents,(long)rateBasisPoints),5000),10000);
        return grossCents-tax;
    }
    
}
