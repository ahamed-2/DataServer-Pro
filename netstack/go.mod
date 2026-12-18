module com.datasaverpro.app/bridge

go 1.25.0

// gomobile bind requires golang.org/x/mobile to remain in the module graph.
// The gobind tool directive keeps it across `go mod tidy`.
tool golang.org/x/mobile/cmd/gobind

require github.com/sagernet/gvisor v0.0.0-20250811.0-sing-box-mod.1

require (
	github.com/google/btree v1.1.2 // indirect
	golang.org/x/mobile v0.0.0-20260709172247-6129f5bee9d5 // indirect
	golang.org/x/sys v0.47.0 // indirect
	golang.org/x/time v0.7.0 // indirect
)
