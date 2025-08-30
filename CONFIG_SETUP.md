# Configuration Setup

Before running this project, you need to set up your sensitive configuration values.

## Required Setup:

1. **Copy the config template:**
   ```bash
   cp app/src/main/res/values/config.xml app/src/main/res/values/config_local.xml
   ```

2. **Update `config_local.xml` with your actual values:**
   - Replace `YOUR_GOOGLE_CLIENT_ID_HERE` with your Google OAuth Client ID
   - Replace `YOUR_API_BASE_URL_HERE` with your backend API URL

3. **Make sure `config_local.xml` is in your .gitignore** (already done)

## Note:
- `config.xml` contains placeholder values and can be committed to Git
- `config_local.xml` contains real sensitive data and should NEVER be committed
- The app uses values from `config_local.xml` when available, falls back to `config.xml`

## For Production:
Consider using Android's BuildConfig or environment variables for production deployments.