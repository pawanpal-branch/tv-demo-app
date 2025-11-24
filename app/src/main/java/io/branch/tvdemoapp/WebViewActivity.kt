package io.branch.tvdemoapp

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.branch.tvdemoapp.ui.theme.TvDemoAppTheme

class WebViewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("url") ?: "about:blank"
        
        setContent {
            TvDemoAppTheme {
                WebViewScreen(url = url, onClose = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebViewScreen(url: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var webView: WebView? by remember { mutableStateOf(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var currentUrl by remember { mutableStateOf(url) }
    var pageTitle by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = pageTitle.ifEmpty { "Browser" },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                        if (currentUrl.isNotEmpty()) {
                            Text(
                                text = currentUrl,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (canGoBack) {
                        IconButton(onClick = { webView?.goBack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { webView?.reload() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh"
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webView = this
                        setupWebView(
                            context = ctx,
                            onUrlChanged = { newUrl -> currentUrl = newUrl },
                            onTitleChanged = { title -> pageTitle = title },
                            onLoadingChanged = { loading -> isLoading = loading },
                            onCanGoBackChanged = { can -> canGoBack = can }
                        )
                        loadUrl(url)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun WebView.setupWebView(
    context: android.content.Context,
    onUrlChanged: (String) -> Unit,
    onTitleChanged: (String) -> Unit,
    onLoadingChanged: (Boolean) -> Unit,
    onCanGoBackChanged: (Boolean) -> Unit
) {
    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        setSupportMultipleWindows(false)
        allowContentAccess = true
        allowFileAccess = false
        cacheMode = WebSettings.LOAD_DEFAULT
        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        useWideViewPort = true
        loadWithOverviewMode = true
        builtInZoomControls = true
        displayZoomControls = false
        setSupportZoom(true)
        
        // Set desktop user agent
//        userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
//        userAgentString = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Safari/537.36"
        userAgentString = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Mobile Safari/537.36"
    }

    webViewClient = object : WebViewClient() {
        private var isInitialPageLoad = true
        
//        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
//            val url = request?.url?.toString() ?: return false
//            val uri = request.url
//
//            return handleUrlLoading(url, uri)
//        }

        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {

            val url = request?.url.toString()

//             1. Detect Play Store https URL
            if (url.contains("play.google.com/store/apps")) {
                openPlayStore(context, url)
                return true
            }



            if (url.startsWith("dogsapp://")) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            }


            return false // Allow normal loading for all other URLs
        }


        /** Opens Play Store with best handling */
        private fun openPlayStore(context: Context, url: String) {
            try {
                // Parse ?id=com.example.app from the URL
                val packageName = Uri.parse(url).getQueryParameter("id")

                if (!packageName.isNullOrEmpty()) {
                    val marketUri = Uri.parse("market://details?id=$packageName")
                    val intent = Intent(Intent.ACTION_VIEW, marketUri)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                } else {
                    // No package name — fallback to browser
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }

            } catch (e: Exception) {
                // Absolute fallback — open in browser
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        }

        @Deprecated("Deprecated in Java")
        override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
            url ?: return false
            val uri = Uri.parse(url)
            
            return handleUrlLoading(url, uri)
        }
        
        private fun handleUrlLoading(url: String, uri: Uri): Boolean {
            // Check if it's a special scheme (not http/https)
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                return handleSpecialScheme(context, uri)
            }
            
            // Allow the initial page to load without interception
            // Only check for external app handling on redirects/subsequent navigations
            if (!isInitialPageLoad) {
                // Check if this URL should be handled by another app (app links, deep links)
                if (shouldHandleWithExternalApp(context, uri)) {
                    return handleWithExternalApp(context, uri)
                }
            }
            
            // Load in WebView
            return false
        }
        
        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            // After the first page starts loading, mark initial load as complete
            isInitialPageLoad = false
            onLoadingChanged(true)
            url?.let { onUrlChanged(it) }
            onCanGoBackChanged(view?.canGoBack() ?: false)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            onLoadingChanged(false)
            url?.let { onUrlChanged(it) }
            view?.title?.let { onTitleChanged(it) }
            onCanGoBackChanged(view?.canGoBack() ?: false)
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            super.onReceivedError(view, request, error)
            if (request?.isForMainFrame == true) {
                val url = request.url.toString()
                
                // Check if error is due to unknown URL scheme (custom schemes like dogsapp://)
                // ERROR_UNSUPPORTED_SCHEME is the constant for unknown URL schemes
                if (error?.errorCode == WebViewClient.ERROR_UNSUPPORTED_SCHEME) {
                    // Try to handle as special scheme
                    val handled = handleSpecialScheme(context, request.url)
                    if (!handled) {
                        Toast.makeText(
                            context,
                            "No app found to handle this link",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    // For other errors, only show toast if it's not a resource error
                    if (error?.errorCode != WebViewClient.ERROR_HOST_LOOKUP &&
                        error?.errorCode != WebViewClient.ERROR_CONNECT &&
                        error?.errorCode != WebViewClient.ERROR_TIMEOUT) {
                        Toast.makeText(
                            context,
                            "Error loading page: ${error?.description}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            super.onProgressChanged(view, newProgress)
            onLoadingChanged(newProgress < 100)
        }

        override fun onReceivedTitle(view: WebView?, title: String?) {
            super.onReceivedTitle(view, title)
            title?.let { onTitleChanged(it) }
        }
    }
}

/**
 * Handles special URI schemes like tel:, mailto:, intent:, market:, dogsapp:, etc.
 */
private fun handleSpecialScheme(context: android.content.Context, uri: Uri): Boolean {
    return try {
        android.util.Log.d("WebViewActivity", "Attempting to handle URI: $uri with scheme: ${uri.scheme}")
        
        val intent = when (uri.scheme?.lowercase()) {
            "intent" -> {
                // Parse intent: scheme
                Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    component = null
                    selector = null
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            else -> {
                // For other schemes (tel:, mailto:, sms:, dogsapp:, etc.)
                Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }
        
        // Debug: Query all apps that can handle this intent
        val pm = context.packageManager
        val activities = pm.queryIntentActivities(intent, 0)
        android.util.Log.d("WebViewActivity", "Found ${activities.size} activities for URI without categories")
        for (activity in activities) {
            android.util.Log.d("WebViewActivity", "  - ${activity.activityInfo.packageName}")
        }
        
        // First try: with the intent as is
        if (intent.resolveActivity(context.packageManager) != null) {
            android.util.Log.d("WebViewActivity", "Starting activity with basic intent")
            context.startActivity(intent)
            return true
        }
        
        // Second try: add CATEGORY_BROWSABLE if not already present
        if (intent.categories?.contains(Intent.CATEGORY_BROWSABLE) != true) {
            intent.addCategory(Intent.CATEGORY_BROWSABLE)
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                return true
            }
        }
        
        // Third try: add CATEGORY_DEFAULT
        intent.addCategory(Intent.CATEGORY_DEFAULT)
        android.util.Log.d("WebViewActivity", "Trying with CATEGORY_DEFAULT")
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            return true
        }
        
        // Last try: just attempt to start it
        android.util.Log.d("WebViewActivity", "Last attempt: trying to start activity directly")
        try {
            context.startActivity(intent)
            return true
        } catch (e: ActivityNotFoundException) {
            android.util.Log.e("WebViewActivity", "ActivityNotFoundException: ${e.message}")
            
            // If still no app can handle it, try to extract fallback URL from intent: scheme
            if (uri.scheme == "intent") {
                val fallbackUrl = intent.getStringExtra("browser_fallback_url")
                if (fallbackUrl != null) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)))
                    return true
                }
            }
            Toast.makeText(context, "No app found to handle this link", Toast.LENGTH_SHORT).show()
            false
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Error opening link: ${e.message}", Toast.LENGTH_SHORT).show()
        false
    }
}

/**
 * Checks if the URL should be handled by an external app (app links, deep links)
 */
private fun shouldHandleWithExternalApp(context: android.content.Context, uri: Uri): Boolean {
    // Create an intent to check if any app claims this URL
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
    }
    
    val resolveInfos = context.packageManager.queryIntentActivities(
        intent,
        0
    )
    
    // Common browser package patterns
    val browserPatterns = listOf(
        "browser", "chrome", "firefox", "opera", "edge", 
        "samsung", "ucbrowser", "brave", "vivaldi", "duckduckgo"
    )
    
    // Check if there's a specific app (not just browsers) that can handle this
    for (resolveInfo in resolveInfos) {
        val packageName = resolveInfo.activityInfo.packageName
        
        // Skip this app itself
        if (packageName == context.packageName) continue
        
        // Check if it's a browser
        val isBrowser = browserPatterns.any { pattern ->
            packageName.contains(pattern, ignoreCase = true) ||
            resolveInfo.activityInfo.name.contains(pattern, ignoreCase = true)
        }
        
        // If it's not a browser, it's likely an app-specific handler (app link or deep link)
        if (!isBrowser) {
            return true
        }
    }
    
    return false
}

/**
 * Handles URL with external app
 */
private fun handleWithExternalApp(context: android.content.Context, uri: Uri): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            // Exclude this app from handling
            `package` = null
        }
        
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No app found to handle this link", Toast.LENGTH_SHORT).show()
        false
    } catch (e: Exception) {
        Toast.makeText(context, "Error opening link: ${e.message}", Toast.LENGTH_SHORT).show()
        false
    }
}
