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
$catalog = @(
    @('lantern-road','Drama','The Lantern Road',95,'A projectionist returns to her riverside hometown and finds a reel that changes everything she remembers.'),
    @('beyond-delta','Adventure','Beyond the Delta',95,'Two estranged siblings navigate the Mekong on a stolen map and a borrowed boat.'),
    @('midnight-matinee','Comedy','The Midnight Matinee',95,'A night crew has one screening to save a neighborhood cinema from closing.'),
    @('last-signal','Sci-Fi','Last Signal',108,'A coastal radio operator receives a distress call dated twenty years in the future.'),
    @('paper-moons','Romance','Paper Moons',104,'A bookbinder and an architect trade letters while rebuilding a flood-damaged library.'),
    @('rainline','Thriller','Rainline',112,'A train dispatcher must identify a passenger who vanished between two stations.'),
    @('cloud-garden','Animation','The Cloud Garden',89,'A young gardener follows a fallen seed to a city growing above the clouds.'),
    @('along-tide','Documentary','Along the Tide',92,'Three fishing families record a year of change along the central coast.'),
    @('glass-city','Mystery','Glass City',116,'A photographer spots the same stranger reflected in every frame of an unfinished exhibition.'),
    @('summer-orbit','Family','Summer Orbit',99,'A team of school friends builds a backyard observatory during the longest summer of their lives.')
)
$movies = foreach ($entry in $catalog) {
    $slug, $genre, $title, $duration, $description = $entry
    if (!$genres.ContainsKey($genre)) { $genres[$genre] = Request POST '/admin/genres' @{ name=$genre } }
    $found = (Request GET ('/admin/movies?keyword=' + [uri]::EscapeDataString($title))).content |
        Where-Object title -CEQ $title | Select-Object -First 1
    $poster = "/assets/posters/$slug.jpg"
    if (!$found) {
        $found = Request POST '/admin/movies' @{
            title=$title; durationMinutes=$duration; releaseDate='2024-01-01'; genreIds=@($genres[$genre].id)
            description=$description; posterUrl=$poster
        }
    } elseif (!$found.posterUrl -or !$found.description) {
        $detail = Request GET "/admin/movies/$($found.id)"
        $payload = @{
            title=$detail.title; durationMinutes=$detail.durationMinutes; releaseDate=$detail.releaseDate
            genreIds=@($detail.genres | ForEach-Object { $_.id })
            description=$detail.description; posterUrl=$detail.posterUrl
        }
        if (!$payload.description) { $payload.description = $description }
        if (!$payload.posterUrl) { $payload.posterUrl = $poster }
        $found = Request PUT "/admin/movies/$($found.id)" $payload
    }
    $found
}

$existingRooms = @{}
foreach ($room in (Request GET '/admin/rooms')) { $existingRooms[$room.name] = $room }
$rooms = foreach ($name in 'Demo Aurora','Demo Horizon') {
    if ($existingRooms[$name]) { $existingRooms[$name] }
    else { Request POST '/admin/rooms' @{ name=$name; rowCount=5; columnCount=8 } }
}
$now = [DateTimeOffset]::UtcNow.ToOffset([TimeSpan]::FromHours(7))
$published = 0
for ($day = 0; $day -lt 7; $day++) {
    $date = $now.AddDays($day).ToString('yyyy-MM-dd')
    for ($screen = 0; $screen -lt $rooms.Count; $screen++) {
        $room = $rooms[$screen]
        $existing = @((Request GET "/admin/showtimes?roomId=$($room.id)&date=$date&size=100").content)
        for ($slot = 0; $slot -lt 5; $slot++) {
            $hour = (9 + 3 * $slot).ToString('00')
            $start = [DateTimeOffset]::Parse("${date}T${hour}:00:00+07:00")
            if ($start -le $now.AddMinutes(5)) { continue }
            $movie = $movies[$screen * 5 + $slot]
            if ($movie.isVisible -eq $false) { continue }
            $end = $start.AddMinutes($movie.durationMinutes)
            $matching = @($existing | Where-Object {
                $_.movieId -eq $movie.id -and [DateTimeOffset]$_.startTime -eq $start
            })
            $show = $matching | Where-Object { $_.status -in 'DRAFT','PUBLISHED' } | Select-Object -First 1
            if (!$show -and $matching.Count) { continue }
            if (!$show) {
                $collision = $existing | Where-Object {
                    $_.status -in 'DRAFT','PUBLISHED' -and
                    [DateTimeOffset]$_.startTime -lt $end -and [DateTimeOffset]$_.endTime -gt $start
                } | Select-Object -First 1
                if ($collision) { Write-Warning "Preserved existing screening in $($room.name) at $start"; continue }
                $show = Request POST '/admin/showtimes' @{
                    movieId=$movie.id; roomId=$room.id; startTime=$start.UtcDateTime.ToString("yyyy-MM-ddTHH:mm:ss'Z'")
                    ticketPrice=95000 + 10000 * $screen + 5000 * $slot
                }
                $existing += $show
            }
            if ($show.status -eq 'DRAFT') { $show = Request POST "/admin/showtimes/$($show.id)/publish" }
            if ($show.status -eq 'PUBLISHED') { $published++ }
        }
    }
}
Write-Output "Demo catalog: $($movies.Count) movies, $($rooms.Count) rooms, $published upcoming published screenings."
