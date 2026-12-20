# Architecture and protocol

## Data path
Android sender obtains explicit user consent with MediaProjection, creates a virtual display backed by a MediaCodec AVC encoder surface, and sends encoded access units over a TCP socket to the TV app. The TV app accepts one sender at a time and decodes AVC to a SurfaceView using MediaCodec.

## Wire format (prototype v1)
Each packet is:
- 4-byte big-endian magic: `0x53434153` ("SCAS")
- 1-byte track id: `1 = H.264 video`
- 8-byte big-endian presentation timestamp in microseconds
- 4-byte big-endian payload length
- payload bytes

TCP port: 37655.

## Known prototype gaps
- SPS/PPS codec configuration buffers and resolution changes need explicit handling for robust decoder initialization.
- Audio capture/encoding/multiplexing is not implemented in v0.1.
- Automatic crop/letterbox detection is not implemented yet.
- DLNA UPnP MediaRenderer and Miracast Sink are not implemented.
- No pairing, authentication, encryption, congestion control, or reconnect logic.
- Test on real Android TV hardware before relying on this build.
