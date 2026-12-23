$ports = @(5173, 8081, 8082, 3306, 5432)
foreach ($p in $ports) {
    $conn = Get-NetTCPConnection -LocalPort $p -State Listen -ErrorAction SilentlyContinue
    if ($conn) {
        Write-Output "PORT $($p): IN USE by PID $($conn.OwningProcess -join ',')"
    } else {
        Write-Output "PORT $($p): FREE"
    }
}
