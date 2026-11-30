param([string]$EnvFile = '.tmp/demo/demo.env')
$ErrorActionPreference = 'Stop'
$settings = @{}
foreach ($line in Get-Content -LiteralPath $EnvFile) {
    if ($line -match "^([A-Z0-9_]+)='(.*)'$") { $settings[$Matches[1]] = $Matches[2] }
}
$base = 'http://127.0.0.1:8088/api/v1'
$headers = @{}
function Request($method, $path, $body) {
    $options = @{ Method=$method; Uri="$base$path"; Headers=$headers; TimeoutSec=8 }
    if ($null -ne $body) {
        $options.ContentType = 'application/json'
        $options.Body = ConvertTo-Json -InputObject $body -Depth 5 -Compress
    }
    Invoke-RestMethod @options
}

$login = $null
for ($attempt = 0; $attempt -lt 45; $attempt++) {
    try {
        $login = Request POST '/auth/login' @{
            email=$settings.CMS_USER_ADMIN_EMAIL; password=$settings.CMS_USER_ADMIN_PASSWORD
        }
        break
    } catch {
        if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -in 400,401,403) { throw }
        Start-Sleep -Seconds 2
    }
}
if (!$login -or $login.user.role -ne 'ADMIN') { throw 'Demo ADMIN login did not become ready.' }
$headers.Authorization = "Bearer $($login.accessToken)"

foreach ($customer in @(@('one','Demo Customer One','DEMO_CUSTOMER_ONE_PASSWORD'), @('two','Demo Customer Two','DEMO_CUSTOMER_TWO_PASSWORD'))) {
    $payload = @{ email="customer-$($customer[0])@cms-demo.example"; fullName=$customer[1]; password=$settings[$customer[2]] }
    try { Request POST '/auth/register' $payload | Out-Null }
    catch {
        if (!$_.Exception.Response -or [int]$_.Exception.Response.StatusCode -ne 409) { throw }
    }
}

$genres = @{}
foreach ($genre in (Request GET '/admin/genres')) { $genres[$genre.name] = $genre }
$movies = @()
foreach ($entry in @(@('Drama','The Lantern Road'),@('Adventure','Beyond the Delta'),@('Comedy','The Midnight Matinee'))) {
    $genre, $title = $entry
    if (!$genres.ContainsKey($genre)) { $genres[$genre] = Request POST '/admin/genres' @{ name=$genre } }
    $found = (Request GET ('/admin/movies?keyword=' + [uri]::EscapeDataString($title))).content |
        Where-Object title -CEQ $title | Select-Object -First 1
    if (!$found) {
        $found = Request POST '/admin/movies' @{
            title=$title; durationMinutes=95; releaseDate='2024-01-01'; genreIds=@($genres[$genre].id)
        }
    }
    $movies += $found
}
$existingRooms = @{}
foreach ($room in (Request GET '/admin/rooms')) { $existingRooms[$room.name] = $room }
$rooms = @()
foreach ($name in 'Demo Screen One','Demo Screen Two') {
    $room = $existingRooms[$name]
    if (!$room) { $room = Request POST '/admin/rooms' @{ name=$name; rowCount=4; columnCount=6 } }
    $rooms += $room
}
for ($day = 1; $day -le 2; $day++) {
    $date = [DateTimeOffset]::UtcNow.ToOffset([TimeSpan]::FromHours(7)).AddDays($day).ToString('yyyy-MM-dd')
    for ($slot = 0; $slot -lt 2; $slot++) {
        $room = $rooms[$slot]
        $movie = $movies[($day - 1 + $slot) % 3]
        $start = "${date}T$((11 + $slot).ToString('00')):00:00Z"
        $show = (Request GET "/admin/showtimes?roomId=$($room.id)&date=$date").content |
            Where-Object { $_.movieId -eq $movie.id -and [DateTimeOffset]$_.startTime -eq [DateTimeOffset]$start -and $_.status -ne 'CANCELLED' } |
            Select-Object -First 1
        if (!$show) {
            $show = Request POST '/admin/showtimes' @{ movieId=$movie.id; roomId=$room.id; startTime=$start; ticketPrice=120000 }
        }
        if ($show.status -eq 'DRAFT') { Request POST "/admin/showtimes/$($show.id)/publish" | Out-Null }
    }
}
Write-Output 'Demo data ready at http://127.0.0.1:8088'
