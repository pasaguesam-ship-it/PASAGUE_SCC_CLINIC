package com.scc.clinic;

import com.scc.clinic.dao.ActivityLogDao;
import com.scc.clinic.dao.DatabaseInitializer;
import com.scc.clinic.dao.MedicineDao;
import com.scc.clinic.dao.StudentDao;
import com.scc.clinic.dao.UserDao;
import com.scc.clinic.dao.VisitDao;
import com.scc.clinic.ui.Authentication;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        DatabaseInitializer.initialize();

        UserDao userDao = new UserDao();
        ActivityLogDao activityLogDao = new ActivityLogDao();
        MedicineDao medicineDao = new MedicineDao();
        StudentDao studentDao = new StudentDao();
        VisitDao visitDao = new VisitDao();
        Scanner scanner = new Scanner(System.in);

        Authentication auth = new Authentication(userDao, activityLogDao, medicineDao, studentDao, visitDao, scanner);
        auth.start();

        scanner.close();
    }
}
