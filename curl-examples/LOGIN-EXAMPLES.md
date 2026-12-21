# Login API Examples

Complete guide for using the authentication/login API.

## 🔐 Login Endpoint

**Endpoint**: `POST /api/v1/auth/login`
**Authentication**: Not required (public endpoint)
**Content-Type**: `application/json`

## 📝 Request Body

```json
{
  "npa": "10012345",
  "password": "password123"
}
```

### Fields:

- `npa` (required): Nomor Pokok Anggota (Member ID)
- `password` (required): User password

## 🚀 Quick Examples

### Example 1: Basic Login

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"10012345","password":"password123"}' \
  | python3 -m json.tool
```

### Example 2: Login and Save Token

```bash
# Login and extract JWT token
JWT_TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"10012345","password":"password123"}' \
  | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])")

# Save token to environment variable
export JWT_TOKEN

# Verify token was saved
echo "Token: ${JWT_TOKEN:0:50}..."
```

### Example 3: Login and Use Token Immediately

```bash
# Get token and use it in the same command chain
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"10012345","password":"password123"}' \
  | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])")

# Use the token to access protected endpoint
curl -X GET http://localhost:8080/api/v1/anggota/count \
  -H "Authorization: Bearer $TOKEN"
```

### Example 4: One-Liner (Login and Access Protected Endpoint)

```bash
curl -X GET http://localhost:8080/api/v1/anggota/count -H "Authorization: Bearer $(curl -s -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" -d '{"npa":"10012345","password":"password123"}' | python3 -c 'import sys, json; print(json.load(sys.stdin)["data"]["accessToken"])')"
```

## ✅ Success Response (200 OK)

```json
{
  "statusCode": 200,
  "timeStamp": 1234567890,
  "message": "Login successful",
  "data": {
    "accessToken": "YOUR_JWT_TOKEN...",
    "tokenType": "Bearer",
    "expiresIn": 3600,
    "npa": "10012345",
    "nama": "Siti Nurhaliza",
    "email": "siti.nurhaliza@example.com",
    "roles": [
      "ROLE_USER",
      "ROLE_ADMIN"
    ],
    "loginAt": "09-10-2025 15:45:30"
  }
}
```

### Response Fields:

- `accessToken`: JWT token for authentication
- `tokenType`: Always "Bearer"
- `expiresIn`: Token validity duration in seconds (3600 = 1 hour)
- `npa`: User's Nomor Pokok Anggota
- `nama`: User's full name
- `email`: User's email address
- `roles`: List of user roles/authorities
- `loginAt`: Timestamp of successful login

## ❌ Error Responses

### Invalid Credentials (401 Unauthorized)

```json
{
  "statusCode": 401,
  "timeStamp": 1234567890,
  "message": "INVALID_CREDENTIALS",
  "data": null
}
```

### Missing Fields (400 Bad Request)

```json
{
  "statusCode": 400,
  "timeStamp": 1234567890,
  "message": "Validation failed",
  "errors": [
    {
      "field": "npa",
      "message": "NPA is required"
    },
    {
      "field": "password",
      "message": "Password is required"
    }
  ]
}
```

### User Not Found (404 Not Found)

```json
{
  "statusCode": 404,
  "timeStamp": 1234567890,
  "message": "USER_NOT_FOUND",
  "data": null
}
```

## 🔑 Using the JWT Token

After successful login, use the `accessToken` in the `Authorization` header for all protected endpoints:

```bash
curl -X GET http://localhost:8080/api/v1/anggota \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### Token Format:

```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

## ⏱️ Token Expiration

- **Validity**: 1 hour (3600 seconds)
- **After Expiration**: You'll receive a 401 Unauthorized response
- **Solution**: Login again to get a new token

## 💡 Pro Tips

### 1. Save Token as Environment Variable

```bash
# Login and save token
export ANNISA_JWT_TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"10012345","password":"password123"}' \
  | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])")

# Use in subsequent requests
curl -X GET http://localhost:8080/api/v1/anggota/count \
  -H "Authorization: Bearer $ANNISA_JWT_TOKEN"
```

### 2. Create Alias for Easy Login

Add to your `~/.bashrc` or `~/.zshrc`:

```bash
annisa_login() {
    local npa=$1
    local password=$2
    export ANNISA_JWT_TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
      -H "Content-Type: application/json" \
      -d "{\"npa\":\"$npa\",\"password\":\"$password\"}" \
      | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])")
    echo "✓ Logged in as $npa"
    echo "Token: ${ANNISA_JWT_TOKEN:0:50}..."
}

annisa_api() {
    curl -H "Authorization: Bearer $ANNISA_JWT_TOKEN" "$@"
}
```

Usage:

```bash
annisa_login "10012345" "password123"
annisa_api -X GET http://localhost:8080/api/v1/anggota/count
```

### 3. Using jq for Better JSON Parsing

If you have `jq` installed:

```bash
# Login and extract token with jq
export JWT_TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"10012345","password":"password123"}' \
  | jq -r '.data.accessToken')

# Pretty print login response
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"10012345","password":"password123"}' \
  | jq '.'
```

### 4. Check Token Expiration

The token contains expiration information. You can decode it (don't validate, just read):

```bash
# Extract token payload (base64 decode)
echo $JWT_TOKEN | cut -d'.' -f2 | base64 -d 2>/dev/null | python3 -m json.tool
```

## 🔒 Security Notes

1. **HTTPS**: In production, always use HTTPS to protect credentials
2. **Token Storage**: Never store tokens in version control or logs
3. **Token Lifetime**: Default is 1 hour, adjust based on security requirements
4. **Password**: Use strong passwords and consider implementing password policies

## 📚 Full Workflow Example

```bash
#!/bin/bash

# 1. Login
echo "Logging in..."
RESPONSE=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"10012345","password":"password123"}')

# 2. Extract token
JWT_TOKEN=$(echo "$RESPONSE" | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])")

if [ -z "$JWT_TOKEN" ]; then
    echo "Login failed!"
    echo "$RESPONSE" | python3 -m json.tool
    exit 1
fi

echo "✓ Login successful!"
echo ""

# 3. Use token to access protected endpoints
echo "Fetching anggota count..."
curl -s -X GET http://localhost:8080/api/v1/anggota/count \
  -H "Authorization: Bearer $JWT_TOKEN"

echo ""
echo ""

echo "Fetching anggota list..."
curl -s -X GET http://localhost:8080/api/v1/anggota?page=0&size=5 \
  -H "Authorization: Bearer $JWT_TOKEN" \
  | python3 -m json.tool

echo ""
echo "✓ All requests completed successfully!"
```

## 🧪 Testing with Different Tools

### Using Postman

1. Import the Postman collection from `curl-examples/Annisa-API.postman_collection.json`
2. Update the `JWT_TOKEN` variable after login
3. Use {{JWT_TOKEN}} in Authorization header

### Using HTTPie

```bash
# Login
http POST http://localhost:8080/api/v1/auth/login npa=10012345 password=password123

# With token
http GET http://localhost:8080/api/v1/anggota/count "Authorization:Bearer YOUR_TOKEN"
```

### Using wget

```bash
wget --post-data='{"npa":"10012345","password":"password123"}' \
  --header='Content-Type: application/json' \
  -O - http://localhost:8080/api/v1/auth/login
```

## 📖 Related Documentation

- [Anggota API Examples](./README.md)
- [One-Liner Commands](./ONE-LINER.md)
- [Postman Collection](./Annisa-API.postman_collection.json)

## ❓ Troubleshooting

### Issue: "Connection refused"

**Solution**: Ensure the application is running on port 8080

### Issue: "Invalid credentials"

**Solution**: Verify your NPA and password are correct

### Issue: "Token expired"

**Solution**: Login again to get a new token

### Issue: "python3: command not found"

**Solution**: Use `python` instead of `python3`, or install Python 3
