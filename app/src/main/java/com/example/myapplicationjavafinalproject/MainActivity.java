package com.example.myapplicationjavafinalproject;
/// === Android 相關 ===

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.FragmentActivity;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


public class MainActivity extends FragmentActivity implements OnMapReadyCallback {
    /// === 變數區 ===
    private GoogleMap mMap;     // 地圖操作核心物件
    private FusedLocationProviderClient fusedLocationClient;    //定位新增
    private ImageButton fabLocate;  // 藍點按鈕
    private List<Marker> markerList = new ArrayList<>();        // 儲存目前地圖上所有標記（便於搜尋與刪除）
    private List<String> allNames = new ArrayList<>();          // 供 AutoCompleteTextView 搜尋提示使用
    /// ======
    ///
    ///
    /// | 功能                      | 對應程式碼                                |
    /// | ---------------          | ------------------------------------ |
    /// | 地圖初始化                | `getMapAsync(this)` → `onMapReady()` |
    /// | 藍點定位按鈕              | `fusedLocationClient`, `fabLocate`   |
    /// | 搜尋功能（自動提示 + 按鈕） | `AutoCompleteTextView`, `btnSearch`  |
    /// | 新增地點按鈕（Dialog）    | `btnToggleAddPlace`                  |
    @Override       // 初始化畫面
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);     //呼叫父類別的 onCreate()，這是必要的，讓 Android 完成基本初始化流程（如元件還原等）。
        setContentView(R.layout.activity_main); //設定目前 Activity 的畫面是 res/layout/activity_main.xml

        // 從 XML 中找到地圖 Fragment（用 R.id.map 標記）並轉型成 SupportMapFragment（是 Google 提供的地圖容器）
        SupportMapFragment mapFragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.map);

        // 確保地圖有找到後，使用 getMapAsync(this) 非同步載入地圖
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);

            // 初始化定位與藍點按鈕
            fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);    // 取得目前 GPS 位置
            fabLocate = findViewById(R.id.fab_locate);                          // 找出畫面中的定位按鈕
            fabLocate.setOnClickListener(v -> moveToCurrentLocation());     // 按下locate按鈕時，執行 moveToCurrentLocation()

            //搜尋列初始化
            AutoCompleteTextView editSearch = findViewById(R.id.editSearch);
            Button btnSearch = findViewById(R.id.btnSearch);
            // 初始化自動提示清單 ((使用 ArrayAdapter 建立提示字串清單，來自 allNames（名稱與地址）
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_dropdown_item_1line, allNames);
            editSearch.setAdapter(adapter); //套用提示字串清單，讓搜尋框具有「輸入提示建議」功能
            // 當使用者點選提示清單中的某一項，就呼叫 searchAndShowMarker() 找出並跳到地圖上對應的位置
            editSearch.setOnItemClickListener((parent, view, position, id) -> {
                String selectedText = parent.getItemAtPosition(position).toString();
                // 呼叫 searchAndShowMarker(keyword) 來查詢並移動畫面到對應地點
                searchAndShowMarker(selectedText);
            });
            // 點擊搜尋按鈕時，讀取輸入的文字
            btnSearch.setOnClickListener(v -> {
                String keyword = editSearch.getText().toString().trim();
                if (keyword.isEmpty()) {    //  若為空，顯示提醒
                    Toast.makeText(this, "請輸入關鍵字", Toast.LENGTH_SHORT).show();
                    return;
                }
                // 呼叫 searchAndShowMarker(keyword) 來查詢並移動畫面到對應地點
                searchAndShowMarker(keyword);
            });
        }

        // 顯示/隱藏新增地點表單
        ImageButton btnToggleAdd = findViewById(R.id.btnToggleAddPlace);    // 找出左下角「新增地點」的按鈕
        btnToggleAdd.setOnClickListener(v -> showAddPlaceDialog());     // 按下按鈕時呼叫showAddPlaceDialog()
    }

    // 將地圖鏡頭移動到使用者目前位置（有權限審查）
    private void moveToCurrentLocation() {
        // 檢查 App 是否取得 精確定位權限（GPS）。如果尚未取得權限，則發起權限申請對話框（代碼 1001 是 requestCode 用於後續識別）
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1001);
            return;
        }
        // 使用 Google Fused Location API 非同步取得裝置最後一次的 GPS 位置。(location 為 Location 類別實例，內含緯度經度等資訊)
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null && mMap != null) { // 確保位置資料與地圖物件都存在再進行操作
                // 將 Location 物件轉換為 Google Maps 用的 LatLng（經緯度）
                LatLng userLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                // 將地圖鏡頭滑動並放大至使用者目前位置，17 表示街道級別的縮放程度
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 17));
            } else {
                // 如果位置抓不到（例如 GPS 未開啟），顯示提示訊息 (Toast是畫面下方閃一下的提示)
                Toast.makeText(this, "無法取得目前位置", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void searchAndShowMarker(String keyword) {
        // 迴圈跑遍你用來儲存所有地圖標記的 markerList（包含從 CSV 載入的和使用者新增的）
        for (Marker marker : markerList) {
            // 取出 title 與 snippet（避免 null）
            String title = marker.getTitle() != null ? marker.getTitle() : "";
            String snippet = marker.getSnippet() != null ? marker.getSnippet() : "";
            // 如果 keyword 這段文字出現在 地點名稱或副標題 中，就算符合
            // 使用 .contains() 是模糊比對 (有toLowerCase忽略大小寫)
            if (title.toLowerCase().contains(keyword) || snippet.toLowerCase().contains(keyword)) {
                // 聚焦地圖並顯示標記訊息
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(marker.getPosition(), 17));
                marker.showInfoWindow();
                return;
            }
        }
        Toast.makeText(this, "找不到符合的結果", Toast.LENGTH_SHORT).show();
    }

    // 開啟新增地點的表單 Dialog (彈出輸入地點表單、搜尋地理資訊並標記、儲存到 CSV)
    private void showAddPlaceDialog() {
        // 載入事先設計好的 dialog UI（來自 res/layout/dialog_add_place.xml）
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_place, null);
        //  綁定表單中的輸入欄與分類下拉式選單
        EditText editInput = dialogView.findViewById(R.id.editPlaceInput);
        Spinner spinner = dialogView.findViewById(R.id.spinnerCategory);

        // 建立一個供 Spinner 使用的選單資料來源（分類清單）
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"醫院", "餐廳", "景點", "其他"});
        // 設定 Spinner 的下拉樣式與資料來源
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(categoryAdapter);

        // 建立對話框物件，設定標題與畫面內容
        new AlertDialog.Builder(this)
                .setTitle("新增地點")
                .setView(dialogView)
                //  取得使用者輸入的地址與選取的分類
                .setPositiveButton("確定", (dialog, which) -> {
                    String userInput = editInput.getText().toString().trim();
                    String category = spinner.getSelectedItem().toString();

                    // 防呆：若沒輸入任何東西則提示
                    if (userInput.isEmpty()) {
                        Toast.makeText(this, "請輸入地點", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    //  使用 Geocoding API 查詢地址對應的經緯度，並透過 callback 回傳
                    getLatLngFromPlace(userInput, (latLng, resolvedName) -> {
                        // 檢查是否已有相同地點 防止重複新增
                        for (Marker marker : markerList) {
                            LatLng pos = marker.getPosition();
                            if (Math.abs(pos.latitude - latLng.latitude) < 0.0001 &&
                                    Math.abs(pos.longitude - latLng.longitude) < 0.0001) {
                                Toast.makeText(this, "此地標已在地圖上", Toast.LENGTH_SHORT).show();
                                return;
                            }
                        }
                        // 選取對應 icon
                        int iconResId = getIconResIdForCategory(category);
                        // 設定地點的圖示、標題、描述與圖示類型，並新增至地圖上
                        Marker marker = mMap.addMarker(new MarkerOptions()
                                .position(latLng)
                                .title(resolvedName)
                                .snippet(category + " | " + userInput)
                                .icon(BitmapDescriptorFactory.fromResource(iconResId)));
                        // 標記這個 marker 是使用者自行新增的（後續可用於刪除辨識）(最後沒用到?)
                        if (marker != null) marker.setTag("user");

                        // 將鏡頭聚焦到新地點位置，縮放級別為 16（街區等級）
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16));
                        // 將新增的地點資訊寫入 user_places.csv，方便下次重新載入地圖時顯示
                        appendPlaceToUserCsv(resolvedName, " ", userInput, category, latLng.latitude, latLng.longitude);
                    });
                })
                .setNegativeButton("取消", null)
                .show();
    }

    // 根據地點類別顯示對應icon
    private int getIconResIdForCategory(String category) {
        switch (category) {
            case "醫院":
                return R.drawable.hospital_icon;
            case "餐廳":
                return R.drawable.restaurant_icon;
            case "景點":
                return R.drawable.spot_icon;
            default:
                return R.drawable.default_icon;
        }
    }

    //  宣告一個回呼介面（callback）， 當查詢完成後，會回傳 經緯度（LatLng）、該地點的實際名稱（由 API 傳回）
    interface OnPlaceFound {
        void onFound(LatLng latLng, String placeName);
    }
    interface OnLocationFound {
        void onFound(LatLng location);
    }
    private void getLatLngFromPlace(String input, OnPlaceFound callback) {
        String apiKey = "AIzaSyBx_UPffuWE8w4gm0YDz4pU_w62aOodT0Q";
        // textsearch 可搜尋模糊地點名稱（比 geocoding 寬鬆）
        String urlStr = "https://maps.googleapis.com/maps/api/place/textsearch/json?query="
                + URLEncoder.encode(input)
                + "&key=" + apiKey;
        // 開一個背景執行緒（避免主執行緒卡住）處理網路連線與資料解析
        new Thread(() -> {
            try {
                StringBuilder result = null;

                // 建立 URL 連線並下載 JSON 結果，使用 HTTP GET 方法
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                // 讀取 API 回傳的 JSON 字串內容，並串接成一整段 JSON 字串
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
                reader.close();
                //Log.d("API_RESPONSE", result.toString());
                //  將字串轉成 JSON 物件
                JSONObject json = new JSONObject(result.toString());
                // results 是 Places API 的搜尋結果清單（陣列）
                JSONArray results = json.getJSONArray("results");
                // 如果有搜尋結果，取出第 1 筆，然後取出座標 經度、緯度、名稱
                if (results.length() > 0) {
                    JSONObject first = results.getJSONObject(0);
                    JSONObject location = first.getJSONObject("geometry").getJSONObject("location");
                    double lat = location.getDouble("lat");
                    double lng = location.getDouble("lng");
                    String name = first.getString("name");
                    // 因為是背景執行緒處理，需使用 runOnUiThread() 把 callback 執行在主執行緒
                    // 回傳地點資訊給 onFound()（呼叫端會決定後續要怎麼用）
                    runOnUiThread(() -> callback.onFound(new LatLng(lat, lng), name));
                } else {    // 若沒有任何結果，則顯示提示訊息
                    runOnUiThread(() ->
                            Toast.makeText(this, "查無相關地點", Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) { // 過程中出現任何錯誤（例如網路失敗、JSON 解析錯），會顯示錯誤訊息
                e.printStackTrace();
                runOnUiThread(() ->
                        Toast.makeText(this, "查詢失敗", Toast.LENGTH_SHORT).show());
            }
        }).start();     // 剛剛都是在建立 匿名執行緒（Thread） 時，最後用 .start() 來啟動它。
    }

    // 將含有逗號的欄位「包成雙引號」
    private String csvSafe(String str) {
        if (str == null) return "";
        if (str.contains(",") || str.contains("\"")) {
            str = str.replace("\"", ""); // 避免雙引號衝突
            return "\"" + str + "\"";
        }
        return str;
    }

    // 每新增一筆地點（不論是搜尋還是手動輸入），就會呼叫這個方法，把資料寫到 CSV 裡面
    private void appendPlaceToUserCsv(String name, String phone, String address,
                                      String category, double lat, double lng) {
        // 使用 try-with-resources 自動關閉資源
        // openFileOutput(...) 開啟 app 專屬資料夾中的 user_places.csv 檔案，MODE_APPEND 表示追加寫入
        // new OutputStreamWriter(...) 把位元組轉成文字（這裡指定使用 UTF-8 編碼）
        // new PrintWriter(...) 建立高階寫入器，可以使用 .println() 等格式化寫法
        try (PrintWriter writer = new PrintWriter(
                new OutputStreamWriter(openFileOutput("user_places.csv", MODE_APPEND), StandardCharsets.UTF_8))) {
            writer.println(csvSafe(name) + "," + csvSafe(phone) + "," + csvSafe(address) + ","
                    + csvSafe(category) + "," + lat + "," + lng);
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "寫入CSV失敗", Toast.LENGTH_SHORT).show();
        }
    }

    // onMapReady 是 Google Maps SDK 的 callback 方法，當地圖初始化完成時自動呼叫。
    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;   // 將回傳的 googleMap 實例儲存在全域變數 mMap 中，以便後續使用（新增 marker、控制鏡頭等）。
        // 載入內建醫院資料（assets 中的 CSV）的 try-catch
        try {
            InputStream is = getAssets().open("data_transformed.csv");
            BufferedReader reader = new BufferedReader(new InputStreamReader(is));
            String line;

            // 跳過表頭 ( 第一行是欄位名稱 )
            reader.readLine();
            // 每一行 CSV 拆解為 tokens[] 陣列
            while ((line = reader.readLine()) != null) {
                String[] tokens = line.split(",");
                if (tokens.length < 8) continue;

                String name = tokens[2];         // 醫院名稱
                String address = tokens[5];      // 醫院地址
                String phone = "(" + tokens[3] + ") " + tokens[4];  // 電話區碼 + 電話
                double lat = Double.parseDouble(tokens[6]);
                double lng = Double.parseDouble(tokens[7]);

                //Google Maps SDK 預設的 UI 控件，
                //當你使用 snippet + title 加在 Marker 上時，就會自動顯示 infoWindow，並在地圖右下角浮出該控制區
                Marker marker = mMap.addMarker(new MarkerOptions()
                        .position(new LatLng(lat, lng))
                        .title(name)
                        .snippet("醫院 | " +address + "，" + phone) // snippet 是副標題，可顯示多行
                        .icon(BitmapDescriptorFactory.fromResource(R.drawable.hospital_icon)));
                if (marker != null) {
                    markerList.add(marker); // 將該 marker 加進 markerList，以便搜尋與刪除
                    allNames.add(name);     // 將名稱與地址加進 AutoComplete 搜尋提示清單
                    allNames.add(address);  // 沿上
                }
            }
            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        // 載入使用者新增的資料（user_places.csv）的 try-catch
        try {
            // 尋找 App 私有儲存空間中的使用者自建地點資料檔案
            File file = new File(getFilesDir(), "user_places.csv");
            if (file.exists()) {
                //  使用 UTF-8 格式讀取檔案（防止亂碼）
                CSVReader reader = new CSVReader(new InputStreamReader(
                        new FileInputStream(file), StandardCharsets.UTF_8));
                String[] tokens;
                while ((tokens = reader.readNext()) != null) {
                    if (tokens.length < 6) continue;

                    try {
                        String name = tokens[0];
                        String phone = tokens[1];
                        String address = tokens[2];
                        String category = tokens[3];
                        double lat = Double.parseDouble(tokens[4]);
                        double lng = Double.parseDouble(tokens[5]);

                        Marker marker = mMap.addMarker(new MarkerOptions()
                                .position(new LatLng(lat, lng))
                                .title(name)
                                .snippet(category + " | " + address)
                                .icon(BitmapDescriptorFactory.fromResource(getIconResIdForCategory(category))));

                        if (marker != null) {
                            marker.setTag("user");
                            markerList.add(marker);
                            allNames.add(name);
                            allNames.add(address);
                        }

                    } catch (NumberFormatException e) {
                        Log.w("CSV_PARSE", "⚠️ 經緯度格式錯誤，跳過此筆資料: " + Arrays.toString(tokens));
                        continue;
                    }
                }
                reader.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        } catch (CsvValidationException e) {
            throw new RuntimeException(e);
        }

        //【1】允許定位權限後，啟用藍點
        // 這段只會在「載入當下」檢查權限狀態。當使用者「點擊允許」權限時，onMapReady() 不會自動被重新呼叫，所以需要下面的[2]
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)  // 確認有取得 GPS 權限
                == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (location != null) {
                    // 若定位成功，就將鏡頭移動到目前位置，縮放至街道等級
                    LatLng userLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 16));
                } else {
                    // 若定位失敗，則移動到預設台灣地圖
                    moveToTaiwan();
                }
            });
        } else {    //  若尚未取得權限，也直接聚焦到台灣全圖
            moveToTaiwan();
        }
        // 支援點選「使用者新增的地點」後刪除
        // 當點擊 infoWindow 時觸發
        mMap.setOnInfoWindowClickListener(marker -> {
            Object tag = marker.getTag();
            if ("user".equals(tag)) {   //  只針對 tag == "user" 的標記進行處理（也就是使用者自建的地點）
                new AlertDialog.Builder(this)
                        .setTitle("是否刪除這個地點？")
                        .setMessage(marker.getTitle() + "\n" + marker.getSnippet())
                        .setPositiveButton("刪除", (dialog, which) -> {
                            deleteFromUserCsv(marker);
                            marker.remove();
                            markerList.remove(marker);
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });
    }

    // 載入鏡頭變成台灣
    private void moveToTaiwan() {
        // LatLng 是 Google Maps SDK 中的「地理座標類別」，包含經緯度
        LatLng taiwan = new LatLng(23.6978, 120.9605);
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(taiwan, 7));
    }

    // [2] 處理使用者允許權限的結果 (這樣使用者允許權限後才有顯示藍點!!!
    // 處理 Android 動態權限請求結果的回呼方法
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        // 調用父類別的實作（習慣上加上這行，以避免遺漏某些內部處理）
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        // 1001 是你之前在 ActivityCompat.requestPermissions(...) 裡自己指定的代碼
        // 有回應（grantResults.length > 0）
        // 第一個權限被允許（PERMISSION_GRANTED）
        if (requestCode == 1001 && grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            // 再次檢查並啟用定位
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) {
                mMap.setMyLocationEnabled(true);    // 開啟 Google Maps 的「藍點」功能，顯示使用者目前位置
                moveToCurrentLocation();            // 鏡頭聚焦到目前 GPS 位置
            }
        }
    }

    // 從 user_places.csv 中刪除對應地點資料
    private void deleteFromUserCsv(Marker markerToDelete) {
        try {
            File file = new File(getFilesDir(), "user_places.csv");             // 原本儲存地點資料的 CSV 檔案
            File tempFile = new File(getFilesDir(), "temp_user_places.csv");    // 用來寫入新資料的暫存檔

            // 用 BufferedReader 逐行讀取舊 CSV
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
            // 用 PrintWriter 將符合條件的行寫入暫存檔
            PrintWriter writer = new PrintWriter(
                    new OutputStreamWriter(new FileOutputStream(tempFile), StandardCharsets.UTF_8));

            String line;
            while ((line = reader.readLine()) != null) {
                String[] tokens = line.split(",");
                if (tokens.length < 6) continue;

                String name = tokens[0];
                String address = tokens[2];
                String category = tokens[3];
                double lat = Double.parseDouble(tokens[4]);
                double lng = Double.parseDouble(tokens[5]);

                // 如果這一行資料不是要刪除的那個地點，才寫進新檔案 (只有要刪除的檔案不會被寫入)
                LatLng pos = markerToDelete.getPosition();
                if (!(Math.abs(lat - pos.latitude) < 0.0001 && Math.abs(lng - pos.longitude) < 0.0001)) {
                    writer.println(line);
                }
            }
            reader.close();
            writer.close();
            file.delete();
            tempFile.renameTo(file);

            Toast.makeText(this, "地點已刪除", Toast.LENGTH_SHORT).show();

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "刪除失敗", Toast.LENGTH_SHORT).show();
        }
    }
}
