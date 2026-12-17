package com.example.agrosmartapp;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;
    private FirebaseAuth auth;
    private FirebaseUser user;
    private FirebaseFirestore db;

    private LinearLayout notificationPanel;
    private boolean isNotificationOpen = false;
    private View dimBackground;
    //private String currentNotificationId = "";

    // 用来标记是否有新通知
    private boolean hasNewNotification = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        user = auth.getCurrentUser();

        // Redirect to login if user is not authenticated
        if (user == null) {
            Intent intent = new Intent(getApplicationContext(), login.class);
            startActivity(intent);
            finish();
        }

        // Toolbar setup
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        // Drawer Layout & Navigation View
        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        // Set up ActionBarDrawerToggle
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawerLayout, toolbar,
                R.string.open_nav, R.string.close_nav);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        // 修改Drawer箭头（汉堡菜单）的颜色
        toggle.getDrawerArrowDrawable().setColor(getResources().getColor(R.color.black));


        // Define drawerlayout and navigation view (can check picture)
        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);

            if (currentFragment instanceof HomeFragment) {
                updateNavigationDrawerSelection(R.id.nav_home);
            } else if (currentFragment instanceof PlaningCalendar) {
                updateNavigationDrawerSelection(R.id.nav_calendar);
            } else if (currentFragment instanceof WeatherForecast) {
                updateNavigationDrawerSelection(R.id.nav_weather);
            } else if (currentFragment instanceof GuidesFragment) {
                updateNavigationDrawerSelection(R.id.nav_guides);
            }
        });


        // Load default fragment
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new HomeFragment()).commit();
            navigationView.setCheckedItem(R.id.nav_home);
        }

        // Load user data in the navigation header
        updateNavHeader();

        // Initialize Notification Panel
        notificationPanel = findViewById(R.id.notification_panel);

        dimBackground = findViewById(R.id.dim_background);

        ImageView btnCloseNotification = findViewById(R.id.btn_close_notification);
        btnCloseNotification.setOnClickListener(v -> hideNotificationPanel());

        // Get notification info （延迟加载通知）
        new Handler().postDelayed(() -> {
            if (!isFinishing()) {
                loadNotifications();
            }
        }, 500); // 延迟500毫秒

        // 监听Firestore是否有新的未读通知
        checkIfHasNotificationFromFirestore();

    }

    /**
     * 该方法会在invalidateOptionsMenu()后自动被调用，用来重新绘制Toolbar右侧菜单
     */
    //Inflate Notification Icon on Toolbar
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.notification_menu, menu);

        MenuItem notificationItem = menu.findItem(R.id.notification);
        View actionView = notificationItem.getActionView();

        // 给自定义布局设置点击事件
        actionView.setOnClickListener(v -> onOptionsItemSelected(notificationItem));

        View badge = actionView.findViewById(R.id.notification_badge);

        // 根据有无新通知，动态决定是否显示
        if (hasNewNotification) {
            badge.setVisibility(View.VISIBLE);
        } else {
            badge.setVisibility(View.GONE);
        }

        return true;
    }

    //Notification Menu Part
    // Handle toolbar menu item clicks
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.notification) {
            if (isNotificationOpen) {
                hideNotificationPanel();
            } else {
                showNotificationPanel();
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * 显示通知面板，并标记所有未读为已读
     */
    private void showNotificationPanel() {
        notificationPanel.setVisibility(View.VISIBLE);
        dimBackground.setVisibility(View.VISIBLE);

        ObjectAnimator slideIn = ObjectAnimator.ofFloat(notificationPanel, "translationX", 250, 0);
        slideIn.setDuration(400);
        slideIn.start();

        // Disable interaction with everything outside the panel, but NOT the close button
        dimBackground.setClickable(true);
        dimBackground.setFocusable(true);
        dimBackground.setFocusableInTouchMode(true);

        notificationPanel.setClickable(true); // Ensure notification panel is still interactive
        isNotificationOpen = true;

    }


    private void hideNotificationPanel() {
        ObjectAnimator slideOut = ObjectAnimator.ofFloat(notificationPanel, "translationX", 0, 250);
        slideOut.setDuration(400);
        slideOut.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                notificationPanel.setVisibility(View.GONE);
                dimBackground.setVisibility(View.GONE);

                dimBackground.setClickable(false);
                dimBackground.setFocusable(false);
                dimBackground.setFocusableInTouchMode(false);

                isNotificationOpen = false;
            }
        });
        slideOut.start();
    }

    public void updateNavigationDrawerSelection(int menuItemId) {
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setCheckedItem(menuItemId);
    }
    //Notification Menu Part End

    //Update User Detail
    private void updateNavHeader() {
        NavigationView navigationView = findViewById(R.id.nav_view);
        View headerView = navigationView.getHeaderView(0);

        ImageView navProfilePic = headerView.findViewById(R.id.nav_profile_pic);
        TextView navUserName = headerView.findViewById(R.id.nav_user_name);
        TextView navUserEmail = headerView.findViewById(R.id.nav_user_email);

        if (user != null) {
            navUserEmail.setText(user.getEmail());

            String userId = user.getUid();
            db.collection("users").document(userId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String username = documentSnapshot.getString("username");
                            navUserName.setText(username);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e("Firebase", "Failed to load user data", e);
                        Toast.makeText(MainActivity.this, "Failed to load user data", Toast.LENGTH_SHORT).show();
                    });

            navUserName.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, ProfilePage.class);
                startActivity(intent);
                finish();
            });

            navProfilePic.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, ProfilePage.class);
                startActivity(intent);
                finish();
            });

        }
    }

    //Update Notification Part
    private void loadNotifications() {
        LinearLayout notificationListContainer = findViewById(R.id.notification_list_container);
        if (notificationListContainer == null) {
            Log.e("MainActivity", "notification_list_container not found!");
            return;
        }
        notificationListContainer.removeAllViews();

        // 如果用户未登录，直接返回
        if (user == null) {
            Log.e("MainActivity", "User is null!");
            return;
        }

        db.collection("notification")
                .whereEqualTo("n_usersID", user.getUid())
                .orderBy("n_timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        // 没有任何通知
                        View emptyView = getLayoutInflater().inflate(
                                R.layout.notification_empty_state,
                                notificationListContainer,
                                false
                        );
                        notificationListContainer.addView(emptyView);
                        return;
                    }

                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        // 取出文档字段
                        final String notificationId = doc.getString("notificationID");
                        String status = doc.getString("n_job_status");
                        String isoDate = doc.getString("n_date");  // 用户在日历里选的日期
                        String jobDesc = doc.getString("n_job_describe");

                        // 是否已读
                        Boolean readValue = doc.getBoolean("n_isRead");
                        boolean isRead = (readValue != null && readValue);

                        // inflate 单个通知布局
                        View notificationItem = getLayoutInflater().inflate(
                                R.layout.notification_item,
                                notificationListContainer,
                                false
                        );

                        // 设置通知标题
                        TextView notificationTitle = notificationItem.findViewById(R.id.notification_title);
                        notificationTitle.setText(getString(R.string.crop_planning_calendarUnderline));

                        // 根据 status 显示详情
                        String formattedTaskDate = formatNotificationDate(isoDate);
                        TextView notificationDetail = notificationItem.findViewById(R.id.notification_detail);
                        if ("removed".equals(status)) {
                            notificationDetail.setText(
                                    "Your plan on " + formattedTaskDate + " has been removed."
                            );
                        } else if ("completed".equals(status)) {
                            notificationDetail.setText(
                                    "Congratulations! Your job on " + formattedTaskDate + " has been completed."
                            );
                        } else {
                            // 默认 "pending" 或其他
                            notificationDetail.setText(
                                    "Don't forget your job on " + formattedTaskDate + "."
                                            + "\n\nWork still need to be done:\n\t\t\t- " + jobDesc
                            );
                        }

                        // 取出通知创建时间 n_timestamp
                        Object createdTimeObj = doc.get("n_timestamp");
                        long createdTime = -1L;
                        if (createdTimeObj != null) {
                            if (createdTimeObj instanceof Long) {
                                createdTime = (Long) createdTimeObj;
                            } else if (createdTimeObj instanceof String) {
                                try {
                                    createdTime = Long.parseLong((String) createdTimeObj);
                                } catch (NumberFormatException e) {
                                    Log.e("MainActivity", "Error parsing n_timestamp: " + e.getMessage());
                                }
                            }
                        }

                        // 用 createdTime 来判断 "Today"/"Yesterday"/完整日期
                        TextView dateView = notificationItem.findViewById(R.id.date);
                        if (createdTime > 0) {
                            String relativeDate = getRelativeDate(createdTime);
                            dateView.setText(relativeDate);
                        } else {
                            // 如果没有这个字段，就显示 "--/--"
                            dateView.setText("--/--");
                        }

                        // 设置时间 (小时:分钟)
                        TextView timeView = notificationItem.findViewById(R.id.time);
                        if (createdTime > 0) {
                            SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
                            timeView.setText(timeFormat.format(new Date(createdTime)));
                        } else {
                            timeView.setText("--:--");
                        }

                        // 删除按钮
                        ImageView trashIcon = notificationItem.findViewById(R.id.trash_icon);
                        trashIcon.setOnClickListener(v -> {
                            new AlertDialog.Builder(MainActivity.this)
                                    .setIcon(android.R.drawable.ic_dialog_alert)
                                    .setTitle("Delete Notification")
                                    .setMessage("Do you really want to delete this notification?")
                                    .setPositiveButton("Yes", (dialog, which) -> {
                                        deleteNotification(notificationId);
                                    })
                                    .setNegativeButton("No", null)
                                    .show();
                        });

                        // 未读/已读背景
                        if (!isRead) {
                            notificationItem.setBackgroundColor(
                                    ContextCompat.getColor(MainActivity.this, android.R.color.holo_orange_light)
                            );
                        } else {
                            notificationItem.setBackgroundColor(
                                    ContextCompat.getColor(MainActivity.this, android.R.color.white)
                            );
                        }

                        // 点击单条 => 若未读，则标记为已读
                        notificationItem.setOnClickListener(v -> {
                            if (!isRead) {
                                notificationItem.setBackgroundColor(
                                        ContextCompat.getColor(MainActivity.this, android.R.color.white)
                                );
                                doc.getReference().update("n_isRead", true)
                                        .addOnSuccessListener(aVoid -> {
                                            // ...
                                        })
                                        .addOnFailureListener(e -> {
                                            Log.e("MainActivity", "Failed to mark single notification as read: " + e.getMessage());
                                        });
                            }
                        });

                        notificationListContainer.addView(notificationItem);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("MainActivity", "Error loading notifications: " + e.getMessage());
                    Toast.makeText(MainActivity.this, "Failed to load notifications: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }



    // 同步指定任务到 notification 表
    public void syncJobToNotification(String jobDocId) {
        // 直接 new 一条通知
        db.collection("CropPlanningJobs").document(jobDocId)
                .get()
                .addOnSuccessListener(doc -> {
                    String isoDate ="";
                    String jobDesc = "";
                    String notificationStatus= "pending";

                    if (doc.exists()) {
                        isoDate = doc.getString("date"); // 例如 "yyyy-MM-dd"
                        jobDesc = doc.getString("job_describe");
                        String jobStatus = doc.getString("job_status"); // "not done" 或 "done"
                        notificationStatus = "not done".equals(jobStatus) ? "pending" : "completed";

                    }
                    addNotification("", jobDesc, isoDate, notificationStatus);
                })
                .addOnFailureListener(e -> {
                    Log.e("Firebase", "Failed to load notifications", e); // 记录详细错误信息
                    String errorMessage = e.getMessage() != null ? e.getMessage() : "Unknown error occurred";
                    Toast.makeText(MainActivity.this, "Failed to load notifications: " + errorMessage, Toast.LENGTH_SHORT).show();
                });
    }


    public void addNotification(String notificationText, String jobDescribe, String isoDate, String status) {
        DocumentReference docRef = db.collection("notification").document();
        String notificationId = docRef.getId(); // 自动生成的通知ID

        // 使用当前系统日期
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        Map<String, Object> notificationData = new HashMap<>();
        notificationData.put("notificationID", notificationId);
        notificationData.put("n_usersID", user.getUid());
        notificationData.put("n_job_describe", jobDescribe);
        notificationData.put("n_date", isoDate); // 这是用户选的日期
        notificationData.put("n_created_date", currentDate); // 这是手机当前日期(yyyy-MM-dd)
        notificationData.put("n_job_status", status);
        notificationData.put("n_timestamp", String.valueOf(System.currentTimeMillis())); // 手机当前时间(毫秒)
        notificationData.put("n_isRead", false); // 新通知默认未读

        docRef.set(notificationData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(MainActivity.this, "Notification added.", Toast.LENGTH_SHORT).show();
                    // 加载更新后的通知
                    loadNotifications();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "Failed to add notification: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * 删除指定 notificationID 的通知
     */
    private void deleteNotification(String notificationId) {
        db.collection("notification").document(notificationId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(MainActivity.this, "Notification deleted.", Toast.LENGTH_SHORT).show();
                    // 重新加载通知数据以更新UI
                    loadNotifications();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "Failed to delete notification: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * 将 ISO 格式日期（"yyyy-MM-dd"）转换为用户友好的格式，
     * 如 "4 April 2025 (Friday)"
     */
    private String formatNotificationDate(String isoDate) {
        SimpleDateFormat sdfInput = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        try {
            Date date = sdfInput.parse(isoDate);
            SimpleDateFormat sdfOutput = new SimpleDateFormat("d MMMM yyyy (EEEE)", Locale.getDefault());
            return sdfOutput.format(date);
        } catch (Exception e) {
            e.printStackTrace();
            return isoDate;
        }
    }

    /**
     * 根据 ISO 格式日期返回 "Today"、"Yesterday" 或具体日期（"dd-MM-yyyy"）
     */
    private String getRelativeDate(long timestamp) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timestamp);

        Calendar today = Calendar.getInstance();
        if (calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                && calendar.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
            return "Today";
        }

        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (calendar.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR)
                && calendar.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)) {
            return "Yesterday";
        }

        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(calendar.getTime());
    }


    /**
     * 从 Firestore 判断是否有 "pending" 状态的通知（示例）
     * 查询完后会更新 hasNewNotification，并刷新菜单
     */
    private void checkIfHasNotificationFromFirestore() {
        if (user == null) return;

        db.collection("notification")
                .whereEqualTo("n_usersID", user.getUid())
                .whereEqualTo("n_isRead", false)

                .addSnapshotListener((querySnapshot, e) -> {
                    if (e != null) {
                        // 监听失败时先隐藏红点
                        hasNewNotification = false;
                        invalidateOptionsMenu();
                        return;
                    }
                    // 如果有结果 => 有未读
                    hasNewNotification = (querySnapshot != null && !querySnapshot.isEmpty());
                    invalidateOptionsMenu();
                });
    }
    //Update Notification Part END


    //Change Page (Fragment)
    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        Fragment selectedFragment = null;
        switch (item.getItemId()) {
            case R.id.nav_home:
                getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new HomeFragment()).addToBackStack(null).commit();
                break;
            case R.id.nav_weather:
                getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new WeatherForecast()).addToBackStack(null).commit();
                break;
            case R.id.nav_calendar:
                getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new PlaningCalendar()).addToBackStack(null).commit();
                break;
            case R.id.nav_guides:
                getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new GuidesFragment()).addToBackStack(null).commit();
                break;
            case R.id.nav_logout:
                FirebaseAuth.getInstance().signOut();
                Intent intent = new Intent(getApplicationContext(), login.class);
                startActivity(intent);
                finish();
                Toast.makeText(this, "Logged out!", Toast.LENGTH_SHORT).show();
                break;
        }
        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}