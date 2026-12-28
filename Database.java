/**Draft 1 no changes made*/
package personal;
import java.sql.*;

public final class Database {

 static final String URL="jdbc:sqlite:expense-planner.db";

 static Connection connect() 
 throws SQLException { Connection c=DriverManager.getConnection(URL);
     try(Statement s=c.createStatement())
     {s.execute("PRAGMA foreign_keys=ON");

     } return c; }
 static void init() throws SQLException 
    { try(Connection c=connect();
     Statement s=c.createStatement())
        {
 s.execute("CREATE TABLE IF NOT EXISTS users(id INTEGER PRIMARY KEY, username TEXT UNIQUE NOT NULL, password_hash TEXT NOT NULL)");

 s.execute("CREATE TABLE IF NOT EXISTS ledgers(id INTEGER PRIMARY KEY, user_id INTEGER NOT NULL REFERENCES users(id), name TEXT NOT NULL, plan TEXT NOT NULL DEFAULT '50/30/20', income_tax_bp INTEGER NOT NULL DEFAULT 0, sales_tax_bp INTEGER NOT NULL DEFAULT 0, taxes_on INTEGER NOT NULL DEFAULT 0)");

 s.execute("CREATE TABLE IF NOT EXISTS categories(id INTEGER PRIMARY KEY, ledger_id INTEGER NOT NULL REFERENCES ledgers(id), name TEXT NOT NULL, percent INTEGER NOT NULL, balance_cents INTEGER NOT NULL DEFAULT 0, UNIQUE(ledger_id,name))");

 s.execute("CREATE TABLE IF NOT EXISTS transactions(id INTEGER PRIMARY KEY, ledger_id INTEGER NOT NULL REFERENCES ledgers(id), category_id INTEGER, kind TEXT NOT NULL, amount_cents INTEGER NOT NULL, date TEXT NOT NULL, description TEXT, expense_status TEXT DEFAULT 'OPEN', FOREIGN KEY(category_id) REFERENCES categories(id))");

 s.execute("CREATE TABLE IF NOT EXISTS history(id INTEGER PRIMARY KEY, ledger_id INTEGER NOT NULL REFERENCES ledgers(id), date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, detail TEXT NOT NULL)");

 s.execute("CREATE TABLE IF NOT EXISTS savings_goals(id INTEGER PRIMARY KEY, ledger_id INTEGER NOT NULL REFERENCES ledgers(id), name TEXT NOT NULL, target_cents INTEGER NOT NULL CHECK(target_cents>0), saved_cents INTEGER NOT NULL DEFAULT 0 CHECK(saved_cents>=0), strategy TEXT NOT NULL, funding_mode TEXT NOT NULL, deadline TEXT, income_cents INTEGER, income_frequency TEXT, hours_per_period REAL, editable INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL DEFAULT 'ACTIVE')");

 s.execute("CREATE TABLE IF NOT EXISTS savings_goal_events(id INTEGER PRIMARY KEY, goal_id INTEGER NOT NULL REFERENCES savings_goals(id), ledger_id INTEGER NOT NULL REFERENCES ledgers(id), event_date TEXT NOT NULL, amount_cents INTEGER NOT NULL, detail TEXT NOT NULL)");
         }
    }
}
