#!/bin/bash

# ==============================================================================
# Curl Example: Login to get JWT Token
# ==============================================================================
# Endpoint: POST /api/v1/auth/login
# Description: Authenticate with NPA and password to get JWT access token
# ==============================================================================

# API Base URL
BASE_URL="http://localhost:8080"

echo "================================================================================"
echo "Login API Example"
echo "================================================================================"
echo ""

# ==============================================================================
# Example 1: Basic Login (Replace with your actual credentials)
# ==============================================================================
echo "Example 1: Login with NPA and password"
echo "--------------------------------------------------------------------------------"
curl -X POST "${BASE_URL}/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "npa": "10012345",
    "password": "password123"
  }' | python3 -m json.tool

echo -e "\n"

# ==============================================================================
# Example 2: Login and extract JWT token (save to variable)
# ==============================================================================
echo "Example 2: Login and save JWT token to variable"
echo "--------------------------------------------------------------------------------"
RESPONSE=$(curl -s -X POST "${BASE_URL}/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "npa": "10012345",
    "password": "password123"
  }')

# Extract token using python
JWT_TOKEN=$(echo "$RESPONSE" | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])" 2>/dev/null)

if [ -n "$JWT_TOKEN" ]; then
    echo "✓ Login successful!"
    echo "JWT Token: ${JWT_TOKEN:0:50}..."
    echo ""
    echo "You can now use this token for authenticated requests:"
    echo "export JWT_TOKEN=\"$JWT_TOKEN\""
else
    echo "✗ Login failed!"
    echo "$RESPONSE" | python3 -m json.tool
fi

echo -e "\n"

# ==============================================================================
# Example 3: Login with error (invalid credentials)
# ==============================================================================
echo "Example 3: Login with invalid credentials"
echo "--------------------------------------------------------------------------------"
curl -X POST "${BASE_URL}/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "npa": "invalid_npa",
    "password": "wrong_password"
  }' | python3 -m json.tool

echo -e "\n"

# ==============================================================================
# Example 4: Use token to access protected endpoint
# ==============================================================================
if [ -n "$JWT_TOKEN" ]; then
    echo "Example 4: Using JWT token to access protected endpoint"
    echo "--------------------------------------------------------------------------------"
    echo "Fetching anggota count with JWT token..."
    curl -X GET "${BASE_URL}/api/v1/anggota/count" \
      -H "Authorization: Bearer $JWT_TOKEN" \
      -H "Accept: application/json"

    echo -e "\n"
fi

echo "================================================================================"
echo "✅ Examples completed!"
echo "================================================================================"
