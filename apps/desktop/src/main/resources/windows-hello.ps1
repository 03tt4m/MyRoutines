try {
    $ErrorActionPreference = 'Stop'
    Add-Type -AssemblyName System.Runtime.WindowsRuntime
    $null = [Windows.Security.Credentials.UI.UserConsentVerifier, Windows.Security.Credentials.UI, ContentType = WindowsRuntime]
    $asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' } | Select-Object -First 1
    function Wait-Result($operation, $type) { $task = $asTask.MakeGenericMethod($type).Invoke($null, @($operation)); $task.Wait(); $task.Result }
    $available = [string](Wait-Result ([Windows.Security.Credentials.UI.UserConsentVerifier]::CheckAvailabilityAsync()) ([Windows.Security.Credentials.UI.UserConsentVerifierAvailability]))
    if ($available -eq 'DeviceBusy') { exit 13 }
    if ($available -ne 'Available') { exit 12 }
    $verified = [string](Wait-Result ([Windows.Security.Credentials.UI.UserConsentVerifier]::RequestVerificationAsync($env:MYROUTINES_HELLO_REASON)) ([Windows.Security.Credentials.UI.UserConsentVerificationResult]))
    if ($verified -eq 'Verified') { exit 10 }
    if ($verified -eq 'Canceled' -or $verified -eq 'RetriesExhausted') { exit 11 }
    exit 13
} catch {
    exit 13
}

