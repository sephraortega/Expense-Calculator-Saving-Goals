//**Draft 1, no changes made*/
package personal;
import java.math.*;

public final class Money {
     private Money(){} 
     public static long cents(String s){
        try{
            BigDecimal v=new BigDecimal(s).setScale(2,RoundingMode.UNNECESSARY);
             if(v.signum()<=0)throw new IllegalArgumentException("Amount must be positive.");
             return v.movePointRight(2).longValueExact();
            }
        catch(NumberFormatException|ArithmeticException e){
            throw new IllegalArgumentException("Enter a positive amount with at most two decimal places.");
        }
    } 
    public static String show(long c){
        return String.format("$%.2f",c/100.0);
    }
 }
